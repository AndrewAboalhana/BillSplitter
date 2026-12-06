-- Bill Splitter backend: profiles, groups, invites, expenses, settlements, scan quota.
-- All money is stored as integer minor units (piasters) to avoid floating point errors.
-- Clients READ through PostgREST (RLS applies) and WRITE only through the RPCs below.

create extension if not exists pgcrypto with schema extensions;

-- ---------------------------------------------------------------- profiles
create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  display_name text not null check (char_length(display_name) between 1 and 60),
  created_at timestamptz not null default now()
);

create function public.handle_new_user() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  insert into public.profiles (id, display_name)
  values (
    new.id,
    coalesce(
      nullif(left(trim(coalesce(new.raw_user_meta_data ->> 'display_name', '')), 60), ''),
      nullif(left(split_part(coalesce(new.email, ''), '@', 1), 60), ''),
      'User'
    )
  )
  on conflict (id) do nothing;
  return new;
end $$;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- ---------------------------------------------------------------- groups
create table public.groups (
  id uuid primary key default gen_random_uuid(),
  name text not null check (char_length(trim(name)) between 1 and 60),
  currency text not null default 'EGP' check (char_length(currency) between 1 and 8),
  created_by uuid references public.profiles (id) on delete set null,
  created_at timestamptz not null default now()
);

create table public.group_members (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups (id) on delete cascade,
  user_id uuid references public.profiles (id) on delete set null,
  ghost_name text check (ghost_name is null or char_length(trim(ghost_name)) between 1 and 60),
  role text not null default 'member' check (role in ('owner', 'member')),
  joined_at timestamptz not null default now(),
  constraint member_has_identity check (user_id is not null or ghost_name is not null)
);
create unique index group_members_one_per_user on public.group_members (group_id, user_id) where user_id is not null;
create index group_members_user_idx on public.group_members (user_id);
create index group_members_group_idx on public.group_members (group_id);

-- When an account is deleted keep the history: turn the member into a named "ghost",
-- and hand ownership to the oldest remaining real member.
create function public.handle_profile_delete() returns trigger
language plpgsql security definer set search_path = public as $$
declare g record; heir uuid;
begin
  for g in select group_id from public.group_members where user_id = old.id and role = 'owner' loop
    select id into heir from public.group_members
      where group_id = g.group_id and user_id is not null and user_id <> old.id
      order by joined_at limit 1;
    if heir is not null then update public.group_members set role = 'owner' where id = heir; end if;
  end loop;
  update public.group_members
    set ghost_name = coalesce(ghost_name, old.display_name), user_id = null, role = 'member'
    where user_id = old.id;
  -- groups left without any real member are removed
  delete from public.groups gr
    where not exists (select 1 from public.group_members m where m.group_id = gr.id and m.user_id is not null)
      and gr.created_by = old.id;
  return old;
end $$;

create trigger before_profile_delete
  before delete on public.profiles
  for each row execute function public.handle_profile_delete();

-- ---------------------------------------------------------------- invites
create table public.group_invites (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups (id) on delete cascade,
  code_hash bytea not null unique,
  created_by uuid references public.profiles (id) on delete set null,
  expires_at timestamptz not null,
  max_uses int not null default 20 check (max_uses between 1 and 200),
  uses int not null default 0 check (uses >= 0),
  revoked boolean not null default false,
  ghost_member_id uuid references public.group_members (id) on delete set null,
  created_at timestamptz not null default now()
);
create index group_invites_group_idx on public.group_invites (group_id);

create table public.join_attempts (
  id bigint generated always as identity primary key,
  user_id uuid not null,
  created_at timestamptz not null default now()
);
create index join_attempts_user_idx on public.join_attempts (user_id, created_at desc);

-- ---------------------------------------------------------------- expenses
create table public.expenses (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups (id) on delete cascade,
  title text not null check (char_length(trim(title)) between 1 and 80),
  amount_cents bigint not null check (amount_cents > 0),
  paid_by uuid not null references public.group_members (id) on delete restrict,
  created_by uuid references public.profiles (id) on delete set null,
  expense_date date not null default current_date,
  created_at timestamptz not null default now()
);
create index expenses_group_idx on public.expenses (group_id, expense_date desc, created_at desc);

create table public.expense_splits (
  expense_id uuid not null references public.expenses (id) on delete cascade,
  member_id uuid not null references public.group_members (id) on delete restrict,
  share_cents bigint not null check (share_cents >= 0),
  primary key (expense_id, member_id)
);

create table public.settlements (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups (id) on delete cascade,
  from_member uuid not null references public.group_members (id) on delete restrict,
  to_member uuid not null references public.group_members (id) on delete restrict,
  amount_cents bigint not null check (amount_cents > 0),
  created_by uuid references public.profiles (id) on delete set null,
  created_at timestamptz not null default now(),
  constraint settlement_distinct check (from_member <> to_member)
);
create index settlements_group_idx on public.settlements (group_id, created_at desc);

-- ---------------------------------------------------------------- scan quota
create table public.scan_usage (
  user_id uuid not null references auth.users (id) on delete cascade,
  day date not null,
  count int not null default 0 check (count >= 0),
  primary key (user_id, day)
);

-- Single source of truth for the daily receipt-scan limit.
create function public.scan_daily_limit() returns int language sql immutable as $$ select 5 $$;

-- Cairo calendar day, so the quota resets at local midnight.
create function public.scan_today() returns date language sql stable as $$
  select (now() at time zone 'Africa/Cairo')::date
$$;

create function public.scan_resets_at() returns timestamptz language sql stable as $$
  select ((public.scan_today() + 1)::timestamp at time zone 'Africa/Cairo')
$$;

-- Atomically takes one scan. Called by the edge function (service role) only.
create function public.consume_scan_quota(p_user uuid)
returns table (allowed boolean, used int, daily_limit int, resets_at timestamptz)
language plpgsql security definer set search_path = public as $$
declare v_count int; v_limit int := public.scan_daily_limit();
begin
  insert into public.scan_usage as su (user_id, day, count)
  values (p_user, public.scan_today(), 1)
  on conflict (user_id, day) do update set count = su.count + 1
    where su.count < v_limit
  returning su.count into v_count;

  if v_count is null then
    select su.count into v_count from public.scan_usage su where su.user_id = p_user and su.day = public.scan_today();
    return query select false, coalesce(v_count, v_limit), v_limit, public.scan_resets_at();
  else
    return query select true, v_count, v_limit, public.scan_resets_at();
  end if;
end $$;

-- Gives the scan back when the AI call fails.
create function public.refund_scan_quota(p_user uuid) returns void
language sql security definer set search_path = public as $$
  update public.scan_usage set count = greatest(count - 1, 0)
  where user_id = p_user and day = public.scan_today();
$$;

-- What the app shows ("3 of 5 left today").
create function public.get_scan_quota()
returns table (used int, daily_limit int, remaining int, resets_at timestamptz)
language sql stable security definer set search_path = public as $$
  select coalesce(su.count, 0), public.scan_daily_limit(),
         greatest(public.scan_daily_limit() - coalesce(su.count, 0), 0), public.scan_resets_at()
  from (select 1) x
  left join public.scan_usage su on su.user_id = auth.uid() and su.day = public.scan_today()
  where auth.uid() is not null;
$$;

-- ---------------------------------------------------------------- RLS helpers
create function public.is_group_member(gid uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.group_members where group_id = gid and user_id = auth.uid())
$$;

create function public.is_group_owner(gid uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.group_members where group_id = gid and user_id = auth.uid() and role = 'owner')
$$;

create function public.shares_group_with(uid uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.group_members a join public.group_members b on a.group_id = b.group_id
    where a.user_id = auth.uid() and b.user_id = uid)
$$;

alter table public.profiles enable row level security;
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.group_invites enable row level security;
alter table public.join_attempts enable row level security;
alter table public.expenses enable row level security;
alter table public.expense_splits enable row level security;
alter table public.settlements enable row level security;
alter table public.scan_usage enable row level security;

create policy profiles_read on public.profiles for select to authenticated
  using (id = auth.uid() or public.shares_group_with(id));
create policy profiles_update_self on public.profiles for update to authenticated
  using (id = auth.uid()) with check (id = auth.uid());

create policy groups_read on public.groups for select to authenticated using (public.is_group_member(id));
create policy members_read on public.group_members for select to authenticated using (public.is_group_member(group_id));
create policy expenses_read on public.expenses for select to authenticated using (public.is_group_member(group_id));
create policy splits_read on public.expense_splits for select to authenticated
  using (exists (select 1 from public.expenses e where e.id = expense_id and public.is_group_member(e.group_id)));
create policy settlements_read on public.settlements for select to authenticated using (public.is_group_member(group_id));
-- group_invites, join_attempts, scan_usage: no policies = no direct access.

revoke all on all tables in schema public from anon, authenticated;
grant select on public.profiles, public.groups, public.group_members, public.expenses,
  public.expense_splits, public.settlements to authenticated;
grant update (display_name) on public.profiles to authenticated;

-- ---------------------------------------------------------------- RPCs (write path)
create function public.create_group(p_name text) returns uuid
language plpgsql security definer set search_path = public as $$
declare v_uid uuid := auth.uid(); v_id uuid;
begin
  if v_uid is null then raise exception 'not_authenticated'; end if;
  if char_length(trim(coalesce(p_name, ''))) not between 1 and 60 then raise exception 'invalid_name'; end if;
  if (select count(*) from public.groups where created_by = v_uid) >= 20 then raise exception 'group_limit'; end if;
  insert into public.groups (name, created_by) values (trim(p_name), v_uid) returning id into v_id;
  insert into public.group_members (group_id, user_id, role) values (v_id, v_uid, 'owner');
  return v_id;
end $$;

create function public.rename_group(p_group uuid, p_name text) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.is_group_owner(p_group) then raise exception 'forbidden'; end if;
  if char_length(trim(coalesce(p_name, ''))) not between 1 and 60 then raise exception 'invalid_name'; end if;
  update public.groups set name = trim(p_name) where id = p_group;
end $$;

create function public.add_ghost_member(p_group uuid, p_name text) returns uuid
language plpgsql security definer set search_path = public as $$
declare v_id uuid;
begin
  if not public.is_group_member(p_group) then raise exception 'forbidden'; end if;
  if char_length(trim(coalesce(p_name, ''))) not between 1 and 60 then raise exception 'invalid_name'; end if;
  if (select count(*) from public.group_members where group_id = p_group) >= 30 then raise exception 'member_limit'; end if;
  insert into public.group_members (group_id, ghost_name) values (p_group, trim(p_name)) returning id into v_id;
  return v_id;
end $$;

-- Returns the plain invite code ONCE; only its hash is stored.
create function public.create_invite(p_group uuid, p_ghost uuid default null, p_ttl_hours int default 168)
returns text language plpgsql security definer set search_path = public, extensions as $$
declare
  alphabet constant text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  v_code text := ''; v_bytes bytea; i int;
begin
  if not public.is_group_owner(p_group) then raise exception 'forbidden'; end if;
  if p_ghost is not null and not exists (
    select 1 from public.group_members where id = p_ghost and group_id = p_group and user_id is null
  ) then raise exception 'invalid_member'; end if;
  v_bytes := gen_random_bytes(10);
  for i in 0..9 loop
    v_code := v_code || substr(alphabet, (get_byte(v_bytes, i) % 32) + 1, 1);
  end loop;
  insert into public.group_invites (group_id, code_hash, created_by, expires_at, max_uses, ghost_member_id)
  values (p_group, digest(v_code, 'sha256'), auth.uid(),
          now() + make_interval(hours => least(greatest(p_ttl_hours, 1), 720)),
          case when p_ghost is null then 20 else 1 end, p_ghost);
  return v_code;
end $$;

create function public.revoke_invites(p_group uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.is_group_owner(p_group) then raise exception 'forbidden'; end if;
  update public.group_invites set revoked = true where group_id = p_group and not revoked;
end $$;

-- Invalid/expired invites return {"ok": false, "error": "..."} (not an exception) so the
-- failed attempt that feeds the throttle is not rolled back.
create function public.preview_invite(p_code text) returns jsonb
language plpgsql security definer set search_path = public, extensions as $$
declare
  v_uid uuid := auth.uid(); v_code text; inv public.group_invites; g public.groups; v_ghost text; v_count int;
begin
  if v_uid is null then raise exception 'not_authenticated'; end if;
  if (select count(*) from public.join_attempts where user_id = v_uid and created_at > now() - interval '10 minutes') >= 10 then
    return jsonb_build_object('ok', false, 'error', 'too_many_attempts');
  end if;
  v_code := upper(regexp_replace(coalesce(p_code, ''), '[^A-Za-z0-9]', '', 'g'));
  select * into inv from public.group_invites where code_hash = digest(v_code, 'sha256');
  if not found or inv.revoked or inv.expires_at < now() or inv.uses >= inv.max_uses then
    insert into public.join_attempts (user_id) values (v_uid);
    return jsonb_build_object('ok', false, 'error', 'invalid_invite');
  end if;
  select * into g from public.groups where id = inv.group_id;
  select count(*) into v_count from public.group_members where group_id = g.id;
  select ghost_name into v_ghost from public.group_members where id = inv.ghost_member_id;
  return jsonb_build_object('ok', true, 'group_id', g.id, 'group_name', g.name, 'member_count', v_count,
                            'ghost_name', v_ghost, 'already_member', public.is_group_member(g.id));
end $$;

create function public.join_group(p_code text) returns jsonb
language plpgsql security definer set search_path = public, extensions as $$
declare
  v_uid uuid := auth.uid(); v_code text; inv public.group_invites; v_ghost public.group_members;
begin
  if v_uid is null then raise exception 'not_authenticated'; end if;
  if (select count(*) from public.join_attempts where user_id = v_uid and created_at > now() - interval '10 minutes') >= 10 then
    return jsonb_build_object('ok', false, 'error', 'too_many_attempts');
  end if;
  v_code := upper(regexp_replace(coalesce(p_code, ''), '[^A-Za-z0-9]', '', 'g'));
  select * into inv from public.group_invites where code_hash = digest(v_code, 'sha256') for update;
  if not found or inv.revoked or inv.expires_at < now() or inv.uses >= inv.max_uses then
    insert into public.join_attempts (user_id) values (v_uid);
    return jsonb_build_object('ok', false, 'error', 'invalid_invite');
  end if;
  if public.is_group_member(inv.group_id) then
    return jsonb_build_object('ok', true, 'group_id', inv.group_id, 'already_member', true);
  end if;
  if (select count(*) from public.group_members where group_id = inv.group_id) >= 30
     and inv.ghost_member_id is null then
    return jsonb_build_object('ok', false, 'error', 'member_limit');
  end if;

  select * into v_ghost from public.group_members
    where id = inv.ghost_member_id and group_id = inv.group_id and user_id is null for update;
  if found then
    update public.group_members set user_id = v_uid, ghost_name = null where id = v_ghost.id;
  else
    insert into public.group_members (group_id, user_id) values (inv.group_id, v_uid);
  end if;
  update public.group_invites set uses = uses + 1 where id = inv.id;
  return jsonb_build_object('ok', true, 'group_id', inv.group_id, 'already_member', false);
end $$;

-- Leaving keeps history: the row becomes a named ghost. Ownership moves on; an empty group is deleted.
create function public.leave_group(p_group uuid) returns void
language plpgsql security definer set search_path = public as $$
declare v_uid uuid := auth.uid(); me public.group_members; heir uuid; v_name text;
begin
  select * into me from public.group_members where group_id = p_group and user_id = v_uid;
  if not found then raise exception 'forbidden'; end if;
  select display_name into v_name from public.profiles where id = v_uid;
  if me.role = 'owner' then
    select id into heir from public.group_members
      where group_id = p_group and user_id is not null and user_id <> v_uid order by joined_at limit 1;
    if heir is not null then update public.group_members set role = 'owner' where id = heir; end if;
  end if;
  update public.group_members set ghost_name = coalesce(v_name, 'Member'), user_id = null, role = 'member' where id = me.id;
  if not exists (select 1 from public.group_members where group_id = p_group and user_id is not null) then
    delete from public.groups where id = p_group;
  end if;
end $$;

create function public.remove_member(p_group uuid, p_member uuid) returns void
language plpgsql security definer set search_path = public as $$
declare m public.group_members; v_name text; v_used boolean;
begin
  if not public.is_group_owner(p_group) then raise exception 'forbidden'; end if;
  select * into m from public.group_members where id = p_member and group_id = p_group;
  if not found then raise exception 'invalid_member'; end if;
  if m.user_id = auth.uid() then raise exception 'use_leave_group'; end if;
  select exists (
    select 1 from public.expenses where paid_by = p_member
    union all select 1 from public.expense_splits where member_id = p_member
    union all select 1 from public.settlements where from_member = p_member or to_member = p_member) into v_used;
  if v_used then
    select display_name into v_name from public.profiles where id = m.user_id;
    update public.group_members set ghost_name = coalesce(m.ghost_name, v_name, 'Member'), user_id = null, role = 'member' where id = p_member;
  else
    delete from public.group_members where id = p_member;
  end if;
end $$;

-- p_splits: [{"member_id": "...", "share_cents": 12345}, ...] must add up to p_amount_cents.
create function public.create_expense(
  p_group uuid, p_title text, p_amount_cents bigint, p_paid_by uuid, p_splits jsonb, p_date date default current_date
) returns uuid language plpgsql security definer set search_path = public as $$
declare v_id uuid; s jsonb; v_sum bigint := 0; v_member uuid; v_share bigint; v_n int := 0;
begin
  if not public.is_group_member(p_group) then raise exception 'forbidden'; end if;
  if char_length(trim(coalesce(p_title, ''))) not between 1 and 80 then raise exception 'invalid_title'; end if;
  if p_amount_cents is null or p_amount_cents <= 0 then raise exception 'invalid_amount'; end if;
  if not exists (select 1 from public.group_members where id = p_paid_by and group_id = p_group) then raise exception 'invalid_payer'; end if;
  if p_splits is null or jsonb_typeof(p_splits) <> 'array' or jsonb_array_length(p_splits) = 0 then raise exception 'invalid_splits'; end if;
  for s in select * from jsonb_array_elements(p_splits) loop
    v_member := (s ->> 'member_id')::uuid; v_share := (s ->> 'share_cents')::bigint;
    if v_share is null or v_share < 0 then raise exception 'invalid_splits'; end if;
    if not exists (select 1 from public.group_members where id = v_member and group_id = p_group) then raise exception 'invalid_splits'; end if;
    v_sum := v_sum + v_share; v_n := v_n + 1;
  end loop;
  if v_sum <> p_amount_cents then raise exception 'splits_mismatch'; end if;
  if (select count(distinct (e ->> 'member_id')) from jsonb_array_elements(p_splits) e) <> v_n then raise exception 'invalid_splits'; end if;

  insert into public.expenses (group_id, title, amount_cents, paid_by, created_by, expense_date)
  values (p_group, trim(p_title), p_amount_cents, p_paid_by, auth.uid(), coalesce(p_date, current_date)) returning id into v_id;
  insert into public.expense_splits (expense_id, member_id, share_cents)
  select v_id, (e ->> 'member_id')::uuid, (e ->> 'share_cents')::bigint from jsonb_array_elements(p_splits) e;
  return v_id;
end $$;

create function public.delete_expense(p_expense uuid) returns void
language plpgsql security definer set search_path = public as $$
declare e public.expenses;
begin
  select * into e from public.expenses where id = p_expense;
  if not found then raise exception 'not_found'; end if;
  if not (e.created_by = auth.uid() or public.is_group_owner(e.group_id)) then raise exception 'forbidden'; end if;
  delete from public.expenses where id = p_expense;
end $$;

create function public.record_settlement(p_group uuid, p_from uuid, p_to uuid, p_amount_cents bigint) returns uuid
language plpgsql security definer set search_path = public as $$
declare v_id uuid;
begin
  if not public.is_group_member(p_group) then raise exception 'forbidden'; end if;
  if p_amount_cents is null or p_amount_cents <= 0 then raise exception 'invalid_amount'; end if;
  if p_from = p_to then raise exception 'invalid_member'; end if;
  if (select count(*) from public.group_members where group_id = p_group and id in (p_from, p_to)) <> 2 then raise exception 'invalid_member'; end if;
  insert into public.settlements (group_id, from_member, to_member, amount_cents, created_by)
  values (p_group, p_from, p_to, p_amount_cents, auth.uid()) returning id into v_id;
  return v_id;
end $$;

-- balance = paid - owed + settlements sent - settlements received (positive: the group owes this member).
create function public.get_group_balances(p_group uuid)
returns table (member_id uuid, display_name text, is_ghost boolean, user_id uuid, balance_cents bigint)
language plpgsql stable security definer set search_path = public as $$
begin
  if not public.is_group_member(p_group) then raise exception 'forbidden'; end if;
  return query
  select m.id,
         coalesce(p.display_name, m.ghost_name, 'Member'),
         m.user_id is null,
         m.user_id,
         (coalesce((select sum(e.amount_cents) from public.expenses e where e.paid_by = m.id), 0)
       - coalesce((select sum(s.share_cents) from public.expense_splits s join public.expenses e on e.id = s.expense_id where s.member_id = m.id and e.group_id = p_group), 0)
       + coalesce((select sum(t.amount_cents) from public.settlements t where t.from_member = m.id), 0)
       - coalesce((select sum(t.amount_cents) from public.settlements t where t.to_member = m.id), 0))::bigint
  from public.group_members m
  left join public.profiles p on p.id = m.user_id
  where m.group_id = p_group
  order by m.joined_at;
end $$;

-- ---------------------------------------------------------------- function privileges
revoke execute on all functions in schema public from public, anon, authenticated;
grant execute on function
  public.create_group(text), public.rename_group(uuid, text), public.add_ghost_member(uuid, text),
  public.create_invite(uuid, uuid, int), public.revoke_invites(uuid), public.preview_invite(text),
  public.join_group(text), public.leave_group(uuid), public.remove_member(uuid, uuid),
  public.create_expense(uuid, text, bigint, uuid, jsonb, date), public.delete_expense(uuid),
  public.record_settlement(uuid, uuid, uuid, bigint), public.get_group_balances(uuid),
  public.get_scan_quota(), public.scan_daily_limit(),
  public.is_group_member(uuid), public.is_group_owner(uuid), public.shares_group_with(uuid)
to authenticated;
grant execute on function public.consume_scan_quota(uuid), public.refund_scan_quota(uuid) to service_role;
