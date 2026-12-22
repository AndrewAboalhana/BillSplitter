-- Profiles v2: @username, Pro title/accent, avatar, private flag, level/streak/badges, public profile,
-- report + block. Money, places and friends are NEVER exposed by the public read; only the owner sees them.

alter table public.profiles add column if not exists username text
  check (username is null or username ~ '^[a-z0-9_]{3,20}$');
create unique index if not exists profiles_username_key on public.profiles (username) where username is not null;
alter table public.profiles add column if not exists title_key text;      -- Pro: one of profile_titles()
alter table public.profiles add column if not exists accent text
  check (accent is null or accent in ('forest', 'night', 'sunset', 'ocean', 'rose'));
alter table public.profiles add column if not exists avatar_ver int not null default 0;  -- 0 = no photo
alter table public.profiles add column if not exists is_private boolean not null default false;

create table if not exists public.profile_reports (
  id uuid primary key default gen_random_uuid(),
  reporter uuid not null references public.profiles (id) on delete cascade,
  target uuid not null references public.profiles (id) on delete cascade,
  reason text not null check (reason in ('name', 'photo', 'spam', 'other')),
  handled boolean not null default false,
  created_at timestamptz not null default now(),
  unique (reporter, target)
);
create table if not exists public.profile_blocks (
  blocker uuid not null references public.profiles (id) on delete cascade,
  blocked uuid not null references public.profiles (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (blocker, blocked)
);
alter table public.profile_reports enable row level security;
alter table public.profile_blocks enable row level security;   -- no policies: RPCs only

-- Preset titles (no free text → nothing to moderate). Keys are stable; the app localizes them.
create or replace function public.profile_titles() returns text[]
language sql immutable as $$
  select array['pizza_king','always_pays','calculator','foodie','coffee_addict','trip_boss','fair_splitter','night_owl']
$$;

-- Stats derived from existing rows only (no extra storage).
create or replace function public.profile_stats(p_uid uuid) returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare
  n_exp int; n_groups int; n_friends int; n_settle int; big_group boolean; same_day int;
  streak int := 0; wk date; lvl_points int; badges jsonb;
begin
  select count(*) into n_exp from expenses where created_by = p_uid;
  select count(*) into n_groups from group_members where user_id = p_uid;
  select count(distinct o.user_id) into n_friends from group_members m
    join group_members o on o.group_id = m.group_id and o.user_id is not null and o.user_id <> p_uid
    where m.user_id = p_uid;
  select count(*) into n_settle from settlements s join group_members m on m.id = s.from_member where m.user_id = p_uid;
  select exists (select 1 from group_members m where m.user_id = p_uid
                 and (select count(*) from group_members x where x.group_id = m.group_id) >= 5) into big_group;
  -- settled the same day the expense landed (any of my settlements made on a day I had an expense in that group)
  select count(*) into same_day from settlements s join group_members m on m.id = s.from_member
    where m.user_id = p_uid and exists (select 1 from expenses e where e.group_id = s.group_id
                                        and e.expense_date = s.created_at::date);
  -- streak = consecutive ISO weeks (ending this or last week) with at least one settlement or expense by me
  wk := date_trunc('week', now())::date;
  if not exists (select 1 from settlements s join group_members m on m.id = s.from_member
                 where m.user_id = p_uid and s.created_at >= wk)
     and not exists (select 1 from expenses where created_by = p_uid and created_at >= wk) then
    wk := wk - 7;
  end if;
  loop
    exit when not (exists (select 1 from settlements s join group_members m on m.id = s.from_member
                           where m.user_id = p_uid and s.created_at >= wk and s.created_at < wk + 7)
                or exists (select 1 from expenses where created_by = p_uid and created_at >= wk and created_at < wk + 7));
    streak := streak + 1; wk := wk - 7;
    exit when streak >= 52;
  end loop;
  lvl_points := n_exp + 2 * n_settle + n_groups;
  badges := jsonb_build_array(
    jsonb_build_object('key', 'first_expense', 'got', n_exp >= 1, 'progress', least(n_exp, 1), 'goal', 1),
    jsonb_build_object('key', 'ten_expenses', 'got', n_exp >= 10, 'progress', least(n_exp, 10), 'goal', 10),
    jsonb_build_object('key', 'same_day', 'got', same_day >= 1, 'progress', least(same_day, 1), 'goal', 1),
    jsonb_build_object('key', 'squad', 'got', big_group, 'progress', case when big_group then 1 else 0 end, 'goal', 1),
    jsonb_build_object('key', 'settler', 'got', n_settle >= 5, 'progress', least(n_settle, 5), 'goal', 5),
    jsonb_build_object('key', 'streak4', 'got', streak >= 4, 'progress', least(streak, 4), 'goal', 4));
  return jsonb_build_object(
    'expenses', n_exp, 'groups', n_groups, 'friends', n_friends, 'streak', streak,
    'level', 1 + floor(sqrt(lvl_points / 3.0))::int,
    'level_progress', round(((sqrt(lvl_points / 3.0)) - floor(sqrt(lvl_points / 3.0)))::numeric, 2),
    'badges', badges);
end $$;

create or replace function public.get_my_profile() returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare me uuid := auth.uid(); p profiles; m_now bigint; m_prev bigint; partner text; r jsonb;
begin
  if me is null then raise exception 'not_authenticated'; end if;
  select * into p from profiles where id = me;
  select coalesce(sum(sp.share_cents), 0) into m_now from expense_splits sp
    join group_members m on m.id = sp.member_id join expenses e on e.id = sp.expense_id
    where m.user_id = me and e.expense_date >= date_trunc('month', now())::date;
  select coalesce(sum(sp.share_cents), 0) into m_prev from expense_splits sp
    join group_members m on m.id = sp.member_id join expenses e on e.id = sp.expense_id
    where m.user_id = me and e.expense_date >= (date_trunc('month', now()) - interval '1 month')::date
      and e.expense_date < date_trunc('month', now())::date;
  select coalesce(op.display_name, o.ghost_name) into partner from expense_splits sp
    join group_members m on m.id = sp.member_id and m.user_id = me
    join expense_splits so on so.expense_id = sp.expense_id and so.member_id <> sp.member_id
    join group_members o on o.id = so.member_id left join profiles op on op.id = o.user_id
    group by 1 order by count(*) desc limit 1;
  r := jsonb_build_object(
    'id', me, 'name', p.display_name, 'username', p.username, 'email', (select email from auth.users where id = me),
    'title', p.title_key, 'accent', p.accent, 'avatar_ver', p.avatar_ver, 'private', p.is_private,
    'instapay', p.instapay_address, 'pro', is_pro(me), 'since', extract(year from p.created_at)::int,
    'month_cents', m_now, 'prev_month_cents', m_prev, 'top_partner', partner);
  return r || profile_stats(me);
end $$;

create or replace function public.username_available(p_username text) returns boolean
language sql stable security definer set search_path = public as $$
  select lower(p_username) ~ '^[a-z0-9_]{3,20}$'
     and not exists (select 1 from profiles where username = lower(p_username) and id <> auth.uid())
$$;

-- Title/accent are Pro-only; a lapsed Pro keeps the columns but they are ignored on read.
create or replace function public.update_profile(p_name text, p_username text, p_title text, p_accent text, p_private boolean)
returns void language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); u text := nullif(lower(trim(coalesce(p_username, ''))), '');
begin
  if me is null then raise exception 'not_authenticated'; end if;
  if coalesce((select banned from profiles where id = me), false) then raise exception 'banned'; end if;
  if char_length(trim(coalesce(p_name, ''))) not between 1 and 60 then raise exception 'bad_name'; end if;
  if u is not null and u !~ '^[a-z0-9_]{3,20}$' then raise exception 'bad_username'; end if;
  if u is not null and exists (select 1 from profiles where username = u and id <> me) then raise exception 'username_taken'; end if;
  if p_title is not null and not (p_title = any (profile_titles())) then raise exception 'bad_title'; end if;
  if (p_title is not null or p_accent is not null) and not is_pro(me) then raise exception 'pro_required'; end if;
  update profiles set display_name = trim(p_name), username = u, title_key = p_title, accent = p_accent,
                      is_private = coalesce(p_private, false)
    where id = me;
end $$;

-- Called after the app uploads/deletes avatars/<uid>/avatar.jpg in Storage; bumps the cache-busting version.
create or replace function public.set_avatar(p_has boolean) returns int
language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); v int;
begin
  if me is null then raise exception 'not_authenticated'; end if;
  update profiles set avatar_ver = case when p_has then greatest(avatar_ver, 0) + 1 else 0 end where id = me
    returning avatar_ver into v;
  return v;
end $$;

-- Public read by @username. Hidden: blocked either way, banned, private (unless we share a group).
create or replace function public.get_public_profile(p_username text) returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare me uuid := auth.uid(); p profiles; pro boolean; shared jsonb;
begin
  if me is null then raise exception 'not_authenticated'; end if;
  select * into p from profiles where username = lower(trim(p_username));
  if p.id is null or coalesce(p.banned, false)
     or exists (select 1 from profile_blocks where (blocker = me and blocked = p.id) or (blocker = p.id and blocked = me))
     or (p.is_private and p.id <> me and not shares_group_with(p.id)) then
    return jsonb_build_object('found', false);
  end if;
  pro := is_pro(p.id);
  select coalesce(jsonb_agg(jsonb_build_object('id', g.id, 'name', g.name, 'icon', g.icon,
           'members', (select count(*) from group_members x where x.group_id = g.id)) order by g.created_at desc), '[]')
    into shared from groups g
    where exists (select 1 from group_members a where a.group_id = g.id and a.user_id = me)
      and exists (select 1 from group_members b where b.group_id = g.id and b.user_id = p.id);
  return jsonb_build_object(
    'found', true, 'id', p.id, 'name', p.display_name, 'username', p.username, 'avatar_ver', p.avatar_ver,
    'pro', pro, 'title', case when pro then p.title_key end, 'accent', case when pro then p.accent end,
    'since', extract(year from p.created_at)::int, 'instapay', case when shares_group_with(p.id) then p.instapay_address end,
    'shared_groups', shared, 'is_me', p.id = me)
    || (profile_stats(p.id) - 'friends' - 'groups');
end $$;

create or replace function public.report_profile(p_target uuid, p_reason text) returns void
language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  if p_target = auth.uid() then raise exception 'self'; end if;
  insert into profile_reports (reporter, target, reason) values (auth.uid(), p_target, p_reason)
    on conflict (reporter, target) do update set reason = excluded.reason, handled = false, created_at = now();
end $$;

create or replace function public.block_profile(p_target uuid, p_block boolean) returns void
language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  if p_block then
    if p_target = auth.uid() then raise exception 'self'; end if;
    insert into profile_blocks (blocker, blocked) values (auth.uid(), p_target) on conflict do nothing;
  else
    delete from profile_blocks where blocker = auth.uid() and blocked = p_target;
  end if;
end $$;

-- Admin: open reports, and clearing a reported name/photo/title.
create or replace function public.admin_profile_reports(p_limit int default 100) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  if not coalesce((select is_admin from profiles where id = auth.uid()), false) then raise exception 'forbidden'; end if;
  return coalesce((select jsonb_agg(x order by x.n desc, x.last desc) from (
    select r.target as id, t.display_name as name, t.username, t.avatar_ver, t.title_key as title,
           count(*) as n, max(r.created_at) as last, jsonb_agg(distinct r.reason) as reasons
    from profile_reports r join profiles t on t.id = r.target
    where not r.handled group by r.target, t.display_name, t.username, t.avatar_ver, t.title_key
    limit greatest(1, least(p_limit, 500))) x), '[]');
end $$;

create or replace function public.admin_resolve_profile(p_target uuid, p_action text) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not coalesce((select is_admin from profiles where id = auth.uid()), false) then raise exception 'forbidden'; end if;
  if p_action = 'reset' then
    update profiles set display_name = 'User', username = null, title_key = null, avatar_ver = 0 where id = p_target;
  elsif p_action <> 'dismiss' then raise exception 'bad_action'; end if;
  update profile_reports set handled = true where target = p_target and not handled;
  perform admin_log('profile_' || p_action, p_target::text, '{}');
end $$;

revoke all on function public.profile_stats(uuid) from public, anon, authenticated;
revoke all on function public.get_my_profile(), public.username_available(text),
  public.update_profile(text, text, text, text, boolean), public.set_avatar(boolean),
  public.get_public_profile(text), public.report_profile(uuid, text), public.block_profile(uuid, boolean),
  public.admin_profile_reports(int), public.admin_resolve_profile(uuid, text), public.profile_titles() from public, anon;
grant execute on function public.get_my_profile(), public.username_available(text),
  public.update_profile(text, text, text, text, boolean), public.set_avatar(boolean),
  public.get_public_profile(text), public.report_profile(uuid, text), public.block_profile(uuid, boolean),
  public.admin_profile_reports(int), public.admin_resolve_profile(uuid, text), public.profile_titles() to authenticated;
