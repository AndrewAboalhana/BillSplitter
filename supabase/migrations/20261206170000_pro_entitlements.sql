-- Pro plan, server side. Written ONLY by the verify-purchase Edge Function (service role).
create table public.entitlements (
  user_id uuid primary key references auth.users(id) on delete cascade,
  product_id text not null,
  status text not null check (status in ('active','grace','canceled','expired','revoked')),
  expires_at timestamptz not null,
  purchase_token_hash text not null,
  updated_at timestamptz not null default now()
);
alter table public.entitlements enable row level security;   -- no policies: clients use my_entitlement()

create or replace function public.is_pro(p_uid uuid default auth.uid()) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.entitlements e
                 where e.user_id = p_uid and e.status in ('active','grace','canceled') and e.expires_at > now())
$$;

create or replace function public.my_entitlement() returns jsonb
language sql stable security definer set search_path = public as $$
  select jsonb_build_object('pro', public.is_pro(), 'expires_at', e.expires_at, 'status', e.status)
  from (select 1) x left join public.entitlements e on e.user_id = auth.uid() and e.expires_at > now()
$$;

-- Group cap: free = max_groups_per_user() (1), Pro = unlimited. The ONLY place that decides it.
create or replace function public.max_groups_for(p_uid uuid) returns int
language sql stable security definer set search_path = public as $$
  select case when public.is_pro(p_uid) then 1000 else public.max_groups_per_user() end
$$;

create or replace function public.create_group(p_name text) returns uuid
language plpgsql security definer set search_path = public as $$
declare v_uid uuid := auth.uid(); v_id uuid;
begin
  if v_uid is null then raise exception 'not_authenticated'; end if;
  if char_length(trim(coalesce(p_name, ''))) not between 1 and 60 then raise exception 'invalid_name'; end if;
  perform pg_advisory_xact_lock(hashtext(v_uid::text));
  if public.my_group_count(v_uid) >= public.max_groups_for(v_uid) then raise exception 'group_limit'; end if;
  insert into public.groups (name, created_by) values (trim(p_name), v_uid) returning id into v_id;
  insert into public.group_members (group_id, user_id, role) values (v_id, v_uid, 'owner');
  return v_id;
end $$;

create or replace function public.join_group(p_code text) returns jsonb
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
  perform pg_advisory_xact_lock(hashtext(v_uid::text));
  if public.my_group_count(v_uid) >= public.max_groups_for(v_uid) then
    return jsonb_build_object('ok', false, 'error', 'group_limit');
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

-- Read-only groups: when Pro lapses, only the oldest group(s) within the free cap stay writable.
create or replace function public.group_is_writable(p_group uuid, p_uid uuid default auth.uid()) returns boolean
language sql stable security definer set search_path = public as $$
  select p_uid is null or public.is_pro(p_uid) or p_group in (
    select group_id from public.group_members where user_id = p_uid
    order by joined_at, id limit public.max_groups_per_user())
$$;

create or replace function public.tg_group_writable() returns trigger
language plpgsql security definer set search_path = public as $$
declare v_gid uuid;
begin
  if tg_table_name = 'groups' then v_gid := new.id;
  elsif tg_op = 'DELETE' then v_gid := old.group_id;
  else v_gid := new.group_id; end if;
  if tg_table_name = 'group_members' then
    if new.user_id is not null then return new; end if;  -- joins are gated elsewhere
  end if;
  if tg_op = 'DELETE' and (current_setting('app.group_teardown', true) = '1'
     or not exists (select 1 from public.groups where id = v_gid)) then return old; end if;  -- teardown/cascade
  if not public.group_is_writable(v_gid) then raise exception 'group_read_only'; end if;
  return case when tg_op = 'DELETE' then old else new end;
end $$;

create trigger expenses_writable before insert or update or delete on public.expenses
  for each row execute function public.tg_group_writable();
create trigger settlements_writable before insert on public.settlements
  for each row execute function public.tg_group_writable();
create trigger invites_writable before insert or update on public.group_invites
  for each row execute function public.tg_group_writable();
create trigger groups_writable before update on public.groups
  for each row execute function public.tg_group_writable();
create trigger ghosts_writable before insert on public.group_members
  for each row execute function public.tg_group_writable();

-- Saved people (Pro): rows are kept after expiry but names never leave the server for free users.
create table public.saved_people (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null check (char_length(name) between 1 and 40),
  created_at timestamptz not null default now()
);
create unique index saved_people_unique on public.saved_people (user_id, lower(name));
alter table public.saved_people enable row level security;   -- no policies: RPCs only

create function public.list_saved_people() returns table (id uuid, name text, locked boolean)
language sql stable security definer set search_path = public as $$
  select sp.id, case when public.is_pro() then sp.name else null end, not public.is_pro()
  from public.saved_people sp where sp.user_id = auth.uid() order by sp.created_at
$$;

create function public.save_person(p_name text) returns uuid
language plpgsql security definer set search_path = public as $$
declare v_id uuid;
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  if not public.is_pro() then raise exception 'pro_required'; end if;
  if char_length(trim(coalesce(p_name, ''))) not between 1 and 40 then raise exception 'invalid_name'; end if;
  if (select count(*) from public.saved_people where user_id = auth.uid()) >= 200 then raise exception 'saved_limit'; end if;
  insert into public.saved_people (user_id, name) values (auth.uid(), trim(p_name))
  on conflict (user_id, lower(name)) do update set name = excluded.name returning id into v_id;
  return v_id;
end $$;

create function public.delete_saved_person(p_id uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.is_pro() then raise exception 'pro_required'; end if;
  delete from public.saved_people where id = p_id and user_id = auth.uid();
end $$;

revoke all on function public.is_pro(uuid), public.max_groups_for(uuid), public.group_is_writable(uuid, uuid),
  public.tg_group_writable() from public, anon, authenticated;
grant execute on function public.is_pro(uuid) to service_role;
grant execute on function public.my_entitlement(), public.list_saved_people(), public.save_person(text),
  public.delete_saved_person(uuid) to authenticated;

-- Fix: the last member leaving a group that has expenses failed (member FKs are ON DELETE RESTRICT).
-- Matters now that the free plan allows only one group: you must always be able to leave it.
create or replace function public.leave_group(p_group uuid) returns void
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
    perform set_config('app.group_teardown', '1', true);          -- lets the write guards pass for this txn
    delete from public.expenses where group_id = p_group;       -- splits cascade
    delete from public.settlements where group_id = p_group;
    delete from public.groups where id = p_group;
  end if;
end $$;
