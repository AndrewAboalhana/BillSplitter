-- Remote config v2: maintenance mode, per-flag rollout (percent / allow-list / min app version), free-form
-- values, and server-side enforcement of the flags (scan, groups, profiles) so the API matches the app.

alter table public.app_config add column if not exists maintenance boolean not null default false;
alter table public.app_config add column if not exists maintenance_ar text not null default '';
alter table public.app_config add column if not exists maintenance_en text not null default '';
-- {"<flag>": {"pct": 0-100, "users": ["<uuid>", ...], "min_version": <int>}}; a flag without an entry = everyone.
alter table public.app_config add column if not exists rollouts jsonb not null default '{}'::jsonb;
-- Free-form strings/numbers the app reads by key (e.g. paywall copy).
alter table public.app_config add column if not exists config_values jsonb not null default '{}'::jsonb;

-- FNV-1a 32-bit over UTF-8 — the app computes the same bucket (core/config/Rollout.kt).
create or replace function public.fnv1a32(p text) returns bigint
language plpgsql immutable as $$
declare h bigint := 2166136261; b bytea := convert_to(p, 'UTF8'); i int;
begin
  for i in 0 .. length(b) - 1 loop
    h := (h # get_byte(b, i)) & 4294967295;
    h := (h * 16777619) & 4294967295;
  end loop;
  return h;
end $$;

create or replace function public.rollout_bucket(p_flag text, p_uid uuid) returns int
language sql immutable as $$ select (public.fnv1a32(p_flag || ':' || p_uid::text) % 100)::int $$;

-- Is [p_flag] on for this user? Global switch → maintenance → allow-list → min version → percent.
-- Unknown platform: the strictest of both rows.
create or replace function public.feature_on(p_flag text, p_uid uuid default auth.uid()) returns boolean
language plpgsql stable security definer set search_path = public as $$
declare plat text; ver int; c record; r jsonb; ok boolean := true; seen boolean := false;
begin
  if p_uid is null then return true; end if;   -- service / anonymous calls are gated elsewhere
  select platform, app_version into plat, ver from profiles where id = p_uid;
  for c in select * from app_config where plat is null or platform = plat loop
    seen := true;
    if c.maintenance or coalesce((c.flags ->> p_flag)::boolean, true) = false then return false; end if;
    r := c.rollouts -> p_flag;
    if r is null then continue; end if;
    if r ? 'users' and (r -> 'users') ? p_uid::text then continue; end if;
    if coalesce((r ->> 'min_version')::int, 0) > coalesce(ver, 0) then return false; end if;
    if rollout_bucket(p_flag, p_uid) >= coalesce((r ->> 'pct')::int, 100) then return false; end if;
  end loop;
  return ok;
end $$;

-- Groups: a paused "groups" flag also stops writes server-side.
create or replace function public.group_is_writable(p_group uuid, p_uid uuid default auth.uid()) returns boolean
language sql stable security definer set search_path = public as $$
  with o as (select user_id from public.group_members where group_id = p_group and role = 'owner' and user_id is not null limit 1)
  select not exists (select 1 from public.group_locks where group_id = p_group)
    and public.feature_on('groups', p_uid) and (
      p_uid is null
      or not exists (select 1 from o)
      or public.is_pro((select user_id from o))
      or p_group in (
        select gm.group_id from public.group_members gm
        where gm.user_id = (select user_id from o) and gm.role = 'owner'
        order by gm.joined_at, gm.id limit public.max_groups_per_user()))
$$;

-- Public profiles: "profiles" flag off → nobody is found.
create or replace function public.get_public_profile(p_username text) returns jsonb
language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); p profiles; pro boolean; shared jsonb;
begin
  if me is null then raise exception 'not_authenticated'; end if;
  if not feature_on('profiles', me) then return jsonb_build_object('found', false, 'disabled', true); end if;
  -- Anti-scraping: exact @username only, at most 30 lookups a minute per account.
  delete from profile_lookups where at < now() - interval '1 hour';
  if (select count(*) from profile_lookups where user_id = me and at > now() - interval '1 minute') >= 30 then
    raise exception 'rate_limited';
  end if;
  insert into profile_lookups (user_id) values (me);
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

-- Dashboard: maintenance, rollouts (merged per flag; null removes), values (replaced).
create or replace function public.admin_update_config(p_patch jsonb, p_platform text default null) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform assert_admin();
  update app_config set
    flags = case when p_patch ? 'flags' then flags || (p_patch -> 'flags') else flags end,
    banner_ar = coalesce(p_patch ->> 'banner_ar', banner_ar),
    banner_en = coalesce(p_patch ->> 'banner_en', banner_en),
    banner_kind = coalesce(p_patch ->> 'banner_kind', banner_kind),
    banner_until = case when p_patch ? 'banner_until' then (p_patch ->> 'banner_until')::timestamptz else banner_until end,
    min_version = coalesce((p_patch ->> 'min_version')::int, min_version),
    latest_version = coalesce((p_patch ->> 'latest_version')::int, latest_version),
    store_url = case when p_platform is not null then coalesce(p_patch ->> 'store_url', store_url) else store_url end,
    support_email = coalesce(p_patch ->> 'support_email', support_email),
    maintenance = coalesce((p_patch ->> 'maintenance')::boolean, maintenance),
    maintenance_ar = coalesce(p_patch ->> 'maintenance_ar', maintenance_ar),
    maintenance_en = coalesce(p_patch ->> 'maintenance_en', maintenance_en),
    rollouts = case when p_patch ? 'rollouts' then jsonb_strip_nulls(rollouts || (p_patch -> 'rollouts')) else rollouts end,
    config_values = case when p_patch ? 'config_values' and jsonb_typeof(p_patch -> 'config_values') = 'object' then p_patch -> 'config_values' else config_values end,
    updated_at = now()
  where p_platform is null or platform = p_platform;
  perform admin_log('update_config', coalesce(p_platform, 'all'), p_patch);
end $$;

grant execute on function public.feature_on(text, uuid) to authenticated, service_role;
grant execute on function public.rollout_bucket(text, uuid) to authenticated, service_role;
