-- Admin dashboard backend (docs/ADMIN-DASHBOARD.md).
-- Access: profiles.is_admin = true (set by hand). The dashboard holds only the anon key; every admin RPC is
-- security definer and starts with assert_admin(). Every admin write is logged in admin_audit.
-- Created by Andrew Abo Alhana — AA

-- 1. identity + activity --------------------------------------------------------------------------
alter table public.profiles add column if not exists is_admin boolean not null default false;
alter table public.profiles add column if not exists last_seen_at timestamptz;
alter table public.profiles add column if not exists platform text check (platform is null or platform in ('android', 'ios'));
alter table public.profiles add column if not exists app_version int;
alter table public.profiles add column if not exists ban_reason text;

create or replace function public.assert_admin() returns void
language plpgsql stable security definer set search_path = public as $$
begin
  if not coalesce((select is_admin from profiles where id = auth.uid()), false) then
    raise exception 'not_admin' using errcode = '42501';
  end if;
end $$;

-- Called by the app on open (any signed-in user). Cheap: at most one write per 10 minutes.
create or replace function public.touch_session(p_platform text, p_version int) returns void
language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is null then return; end if;
  update profiles set last_seen_at = now(),
    platform = case when p_platform in ('android', 'ios') then p_platform else platform end,
    app_version = coalesce(p_version, app_version)
  where id = auth.uid() and (last_seen_at is null or last_seen_at < now() - interval '10 minutes'
    or platform is distinct from p_platform or app_version is distinct from p_version);
end $$;
revoke all on function public.touch_session(text, int) from public, anon;
grant execute on function public.touch_session(text, int) to authenticated;

-- 2. scan events (no images, no receipt text) ---------------------------------------------------------
create table if not exists public.scan_events (
  id bigint generated always as identity primary key,
  user_id uuid references public.profiles (id) on delete set null,
  ok boolean not null,
  error text check (error is null or char_length(error) <= 40),
  items int check (items is null or items >= 0),
  ms int check (ms is null or ms >= 0),
  at timestamptz not null default now()
);
create index if not exists scan_events_at on public.scan_events (at);
alter table public.scan_events enable row level security;  -- no policies: only security definer / service_role

create or replace function public.log_scan_event(p_user uuid, p_ok boolean, p_error text, p_items int, p_ms int) returns void
language sql security definer set search_path = public as $$
  insert into scan_events (user_id, ok, error, items, ms) values (p_user, p_ok, left(p_error, 40), p_items, p_ms);
$$;
revoke all on function public.log_scan_event(uuid, boolean, text, int, int) from public, anon, authenticated;

-- 3. audit ----------------------------------------------------------------------------------------
create table if not exists public.admin_audit (
  id bigint generated always as identity primary key,
  admin_id uuid references public.profiles (id) on delete set null,
  action text not null,
  target text not null default '',
  payload jsonb not null default '{}'::jsonb,
  at timestamptz not null default now()
);
alter table public.admin_audit enable row level security;

create or replace function public.admin_log(p_action text, p_target text, p_payload jsonb) returns void
language sql security definer set search_path = public as $$
  insert into admin_audit (admin_id, action, target, payload) values (auth.uid(), p_action, coalesce(p_target, ''), coalesce(p_payload, '{}'));
$$;
revoke all on function public.admin_log(text, text, jsonb) from public, anon, authenticated;

-- 4. reads ----------------------------------------------------------------------------------------
create or replace function public.admin_overview() returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare r jsonb;
begin
  perform assert_admin();
  select jsonb_build_object(
    'users', (select count(*) from profiles),
    'new_today', (select count(*) from profiles where created_at >= current_date),
    'new_7d', (select count(*) from profiles where created_at >= now() - interval '7 days'),
    'dau', (select count(*) from profiles where last_seen_at >= now() - interval '1 day'),
    'wau', (select count(*) from profiles where last_seen_at >= now() - interval '7 days'),
    'mau', (select count(*) from profiles where last_seen_at >= now() - interval '30 days'),
    'scans_today', (select count(*) from scan_events where at >= current_date),
    'scans_ok_today', (select count(*) from scan_events where at >= current_date and ok),
    'scans_limit_today', (select count(*) from scan_events where at >= current_date and error like 'limit%'),
    'scans_fail_1h', (select count(*) from scan_events where at >= now() - interval '1 hour' and not ok and coalesce(error, '') not like 'limit%'),
    'scans_1h', (select count(*) from scan_events where at >= now() - interval '1 hour' and coalesce(error, '') not like 'limit%'),
    'groups', (select count(*) from groups),
    'groups_7d', (select count(*) from groups where created_at >= now() - interval '7 days'),
    'bills_saved', (select count(*) from bill_history),
    'bills_7d', (select count(*) from bill_history where created_at >= now() - interval '7 days'),
    'pushes_7d', (select count(*) from notifications where kind = 'announcement' and created_at >= now() - interval '7 days'),
    'banned', (select count(*) from profiles where banned),
    'platforms', (select coalesce(jsonb_object_agg(coalesce(platform, 'unknown'), n), '{}') from (select platform, count(*) n from profiles group by platform) p),
    'below_min', (select count(*) from profiles p join app_config c on c.platform = p.platform
                  where p.app_version < c.min_version and p.last_seen_at >= now() - interval '30 days'),
    'funnel', jsonb_build_object(
      'signed_in', (select count(*) from profiles),
      'scanned', (select count(distinct user_id) from scan_usage),
      'saved_bill', (select count(distinct user_id) from bill_history),
      'in_group', (select count(distinct user_id) from group_members where user_id is not null)),
    'new_users_30d', (select coalesce(jsonb_agg(jsonb_build_object('day', d, 'n', n) order by d), '[]') from
      (select created_at::date d, count(*) n from profiles where created_at >= current_date - 29 group by 1) x),
    'scans_30d', (select coalesce(jsonb_agg(jsonb_build_object('day', d, 'ok', ok, 'fail', fail, 'limit', lim) order by d), '[]') from
      (select at::date d, count(*) filter (where ok) ok, count(*) filter (where not ok and coalesce(error, '') not like 'limit%') fail,
              count(*) filter (where error like 'limit%') lim
       from scan_events where at >= current_date - 29 group by 1) y),
    'scans_24h', (select coalesce(jsonb_agg(jsonb_build_object('hour', h, 'ok', ok, 'fail', fail, 'limit', lim) order by h), '[]') from
      (select date_trunc('hour', at) h, count(*) filter (where ok) ok, count(*) filter (where not ok and coalesce(error, '') not like 'limit%') fail,
              count(*) filter (where error like 'limit%') lim
       from scan_events where at >= now() - interval '24 hours' group by 1) z)
  ) into r;
  return r;
end $$;

create or replace function public.admin_users(p_query text default null, p_filter text default 'all', p_limit int default 50, p_offset int default 0)
returns table (id uuid, email text, display_name text, created_at timestamptz, last_seen_at timestamptz, platform text,
               app_version int, scans_7d bigint, groups bigint, banned boolean)
language plpgsql stable security definer set search_path = public as $$
begin
  perform assert_admin();
  return query
  select p.id, u.email::text, p.display_name, p.created_at, p.last_seen_at, p.platform, p.app_version,
    (select coalesce(sum(s.count), 0) from scan_usage s where s.user_id = p.id and s.day >= current_date - 6)::bigint,
    (select count(*) from group_members m where m.user_id = p.id),
    p.banned
  from profiles p join auth.users u on u.id = p.id
  where (p_query is null or p_query = '' or u.email ilike '%' || p_query || '%' or p.display_name ilike '%' || p_query || '%' or p.id::text = p_query)
    and case coalesce(p_filter, 'all')
      when 'active' then p.last_seen_at >= now() - interval '7 days'
      when 'banned' then p.banned
      when 'groups' then exists (select 1 from group_members m where m.user_id = p.id)
      when 'old' then exists (select 1 from app_config c where c.platform = p.platform and p.app_version < c.min_version)
      else true end
  order by p.last_seen_at desc nulls last, p.created_at desc
  limit least(greatest(p_limit, 1), 200) offset greatest(p_offset, 0);
end $$;

create or replace function public.admin_user(p_user uuid) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform assert_admin();
  return (select jsonb_build_object(
    'profile', to_jsonb(p) - 'instapay_address',
    'email', (select email from auth.users where id = p_user),
    'scans_today', (select coalesce(sum(count), 0) from scan_usage where user_id = p_user and day = current_date),
    'scans_30d', (select coalesce(jsonb_agg(jsonb_build_object('day', day, 'n', count) order by day), '[]') from scan_usage where user_id = p_user and day >= current_date - 29),
    'bills', (select count(*) from bill_history where user_id = p_user),
    'groups', (select coalesce(jsonb_agg(jsonb_build_object('id', g.id, 'name', g.name, 'role', m.role)), '[]')
               from group_members m join groups g on g.id = m.group_id where m.user_id = p_user),
    'devices', (select coalesce(jsonb_agg(jsonb_build_object('platform', platform, 'updated_at', updated_at)), '[]') from device_tokens where user_id = p_user))
  from profiles p where p.id = p_user);
end $$;

create or replace function public.admin_scan_stats(p_days int default 7) returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare d int := least(greatest(p_days, 1), 90);
begin
  perform assert_admin();
  return jsonb_build_object(
    'total', (select count(*) from scan_events where coalesce(error, '') not like 'limit%' and at >= now() - make_interval(days => d)),
    'today', (select count(*) from scan_events where coalesce(error, '') not like 'limit%' and at >= current_date),
    'ok_today', (select count(*) from scan_events where ok and at >= current_date),
    'limits_today', (select coalesce(jsonb_object_agg(error, n), '{}') from (select error, count(*) n from scan_events
               where error like 'limit%' and at >= current_date group by error) l),
    'ok', (select count(*) from scan_events where ok and at >= now() - make_interval(days => d)),
    'avg_ms', (select round(avg(ms)) from scan_events where ok and at >= now() - make_interval(days => d)),
    'avg_items', (select round(avg(items)::numeric, 1) from scan_events where ok and at >= now() - make_interval(days => d)),
    'errors', (select coalesce(jsonb_object_agg(error, n), '{}') from (select error, count(*) n from scan_events
               where not ok and coalesce(error, '') not like 'limit%' and at >= now() - make_interval(days => d) group by error) e),
    'by_hour', (select coalesce(jsonb_agg(jsonb_build_object('hour', h, 'n', n, 'avg_ms', ms) order by h), '[]') from
               (select extract(hour from at at time zone 'Africa/Cairo')::int h, count(*) n, round(avg(ms)) ms
                from scan_events where at >= now() - make_interval(days => d) group by 1) x),
    'limit_hits_today', jsonb_build_object(
      'account', (select count(*) from scan_usage where day = current_date and count >= scan_daily_limit()),
      'ip', (select count(*) from scan_ip_usage where day = current_date and count >= 10)),
    'top_today', (select coalesce(jsonb_agg(x order by (x ->> 'n')::int desc), '[]') from (
               (select jsonb_build_object('kind', 'account', 'id', s.user_id, 'label', coalesce(p.display_name, s.user_id::text),
                  'n', s.count, 'banned', coalesce(p.banned, false), 'at_limit', s.count >= scan_daily_limit()) x
                from scan_usage s left join profiles p on p.id = s.user_id where s.day = current_date order by s.count desc limit 8)
               union all
               (select jsonb_build_object('kind', 'ip', 'label', left(ip_hash, 10) || '…', 'n', count, 'at_limit', count >= 10)
                from scan_ip_usage where day = current_date order by count desc limit 4)
               union all
               (select jsonb_build_object('kind', 'device', 'label', left(encode(device_hash, 'hex'), 10) || '…', 'n', count, 'at_limit', count >= scan_daily_limit())
                from scan_device_usage where day = current_date order by count desc limit 4)) u));
end $$;

create or replace function public.admin_groups(p_limit int default 50, p_offset int default 0) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform assert_admin();
  return jsonb_build_object(
    'count', (select count(*) from groups),
    'avg_members', (select round(avg(n)::numeric, 1) from (select count(*) n from group_members group by group_id) x),
    'cents_30d', (select coalesce(sum(amount_cents), 0) from expenses where created_at >= now() - interval '30 days'),
    'sizes', (select coalesce(jsonb_object_agg(bucket, n), '{}') from (select case when n <= 3 then '2-3' when n <= 6 then '4-6'
               when n <= 10 then '7-10' else '11+' end bucket, count(*) n from (select count(*) n from group_members group by group_id) s group by 1) b),
    'expenses_12w', (select coalesce(jsonb_agg(jsonb_build_object('week', w, 'n', n) order by w), '[]') from
               (select date_trunc('week', created_at)::date w, count(*) n from expenses where created_at >= now() - interval '12 weeks' group by 1) e),
    'groups', (select coalesce(jsonb_agg(row_to_json(g)), '[]') from (
               select g.id, g.name, p.display_name owner, g.created_at,
                 (select count(*) from group_members m where m.group_id = g.id) members,
                 (select count(*) from expenses e where e.group_id = g.id) expenses,
                 (select coalesce(sum(amount_cents), 0) from expenses e where e.group_id = g.id) cents,
                 (select max(created_at) from expenses e where e.group_id = g.id) last_activity
               from groups g left join profiles p on p.id = g.created_by
               order by last_activity desc nulls last limit least(greatest(p_limit, 1), 200) offset greatest(p_offset, 0)) g));
end $$;

-- Active users (30 days) per build, so the dashboard can show who a new min/latest version would hit.
create or replace function public.admin_version_counts(p_platform text) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform assert_admin();
  return (select coalesce(jsonb_object_agg(app_version, n), '{}') from (select app_version, count(*) n from profiles
    where platform = p_platform and app_version is not null and last_seen_at >= now() - interval '30 days' group by app_version) v);
end $$;

create or replace function public.admin_list_campaigns() returns setof public.campaigns
language plpgsql stable security definer set search_path = public as $$
begin perform assert_admin(); return query select * from campaigns order by send_at desc limit 200; end $$;

create or replace function public.admin_list_offers() returns setof public.offers
language plpgsql stable security definer set search_path = public as $$
begin perform assert_admin(); return query select * from offers order by starts_at desc limit 200; end $$;

create or replace function public.admin_config() returns setof public.app_config
language plpgsql stable security definer set search_path = public as $$
begin perform assert_admin(); return query select * from app_config order by platform; end $$;

create or replace function public.admin_audit_log(p_limit int default 100) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform assert_admin();
  return (select coalesce(jsonb_agg(row_to_json(a)), '[]') from (
    select a.id, a.at, p.display_name admin, a.action, a.target, a.payload from admin_audit a
    left join profiles p on p.id = a.admin_id order by a.at desc limit least(greatest(p_limit, 1), 500)) a);
end $$;

-- 5. writes (all logged) ---------------------------------------------------------------------------
create or replace function public.admin_set_ban(p_user uuid, p_banned boolean, p_reason text default null) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform assert_admin();
  if p_banned and coalesce(trim(p_reason), '') = '' then raise exception 'reason_required'; end if;
  if p_user = auth.uid() then raise exception 'cannot_ban_self'; end if;
  update profiles set banned = p_banned, ban_reason = case when p_banned then p_reason else null end where id = p_user;
  perform admin_log(case when p_banned then 'ban' else 'unban' end, p_user::text, jsonb_build_object('reason', p_reason));
end $$;

create or replace function public.admin_reset_scans(p_user uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform assert_admin();
  delete from scan_usage where user_id = p_user and day = current_date;
  perform admin_log('reset_scans', p_user::text, '{}');
end $$;

-- p_patch keys (all optional): flags (merged), banner_ar, banner_en, banner_kind, banner_until,
-- min_version, latest_version, store_url, support_email. p_platform null = both rows.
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
    updated_at = now()
  where p_platform is null or platform = p_platform;
  perform admin_log('update_config', coalesce(p_platform, 'all'), p_patch);
end $$;

-- Insert when p->>'id' is missing, else update. Returns the id.
create or replace function public.admin_save_campaign(p jsonb) returns uuid
language plpgsql security definer set search_path = public as $$
declare v_id uuid := (p ->> 'id')::uuid;
begin
  perform assert_admin();
  if v_id is null then
    insert into campaigns (title_ar, title_en, body_ar, body_en, route, audience, platforms, user_ids, send_at, repeat, active)
    values (p ->> 'title_ar', p ->> 'title_en', coalesce(p ->> 'body_ar', ''), coalesce(p ->> 'body_en', ''), coalesce(p ->> 'route', ''),
      coalesce(p ->> 'audience', 'all'),
      case when p ? 'platforms' and jsonb_typeof(p -> 'platforms') = 'array' then array(select jsonb_array_elements_text(p -> 'platforms')) end,
      case when p ? 'user_ids' and jsonb_typeof(p -> 'user_ids') = 'array' then array(select jsonb_array_elements_text(p -> 'user_ids')::uuid) end,
      coalesce((p ->> 'send_at')::timestamptz, now()), coalesce(p ->> 'repeat', 'none'), coalesce((p ->> 'active')::boolean, true))
    returning id into v_id;
  else
    update campaigns set
      title_ar = coalesce(p ->> 'title_ar', title_ar), title_en = coalesce(p ->> 'title_en', title_en),
      body_ar = coalesce(p ->> 'body_ar', body_ar), body_en = coalesce(p ->> 'body_en', body_en),
      route = coalesce(p ->> 'route', route), audience = coalesce(p ->> 'audience', audience),
      platforms = case when p ? 'platforms' then case when jsonb_typeof(p -> 'platforms') = 'array' then array(select jsonb_array_elements_text(p -> 'platforms')) end else platforms end,
      user_ids = case when p ? 'user_ids' then case when jsonb_typeof(p -> 'user_ids') = 'array' then array(select jsonb_array_elements_text(p -> 'user_ids')::uuid) end else user_ids end,
      send_at = coalesce((p ->> 'send_at')::timestamptz, send_at), repeat = coalesce(p ->> 'repeat', repeat),
      active = coalesce((p ->> 'active')::boolean, active)
    where id = v_id;
  end if;
  perform admin_log('save_campaign', v_id::text, p);
  return v_id;
end $$;

create or replace function public.admin_save_offer(p jsonb) returns uuid
language plpgsql security definer set search_path = public as $$
declare v_id uuid := (p ->> 'id')::uuid;
  arr_t text[] := null;
begin
  perform assert_admin();
  if v_id is null then
    insert into offers (shop_name, title_ar, title_en, subtitle_ar, subtitle_en, starts_at, ends_at, active)
    values (p ->> 'shop_name', p ->> 'title_ar', p ->> 'title_en', coalesce(p ->> 'subtitle_ar', ''), coalesce(p ->> 'subtitle_en', ''),
      coalesce((p ->> 'starts_at')::timestamptz, now()), (p ->> 'ends_at')::timestamptz, coalesce((p ->> 'active')::boolean, true))
    returning id into v_id;
  else
    update offers set shop_name = coalesce(p ->> 'shop_name', shop_name), title_ar = coalesce(p ->> 'title_ar', title_ar),
      title_en = coalesce(p ->> 'title_en', title_en), subtitle_ar = coalesce(p ->> 'subtitle_ar', subtitle_ar),
      subtitle_en = coalesce(p ->> 'subtitle_en', subtitle_en), starts_at = coalesce((p ->> 'starts_at')::timestamptz, starts_at),
      ends_at = case when p ? 'ends_at' then (p ->> 'ends_at')::timestamptz else ends_at end,
      active = coalesce((p ->> 'active')::boolean, active)
    where id = v_id;
  end if;
  -- targeting: a key present = set it (JSON null clears it)
  update offers set
    audience = coalesce(p ->> 'audience', audience),
    platforms = case when p ? 'platforms' then case when jsonb_typeof(p -> 'platforms') = 'array' then array(select jsonb_array_elements_text(p -> 'platforms')) end else platforms end,
    langs = case when p ? 'langs' then case when jsonb_typeof(p -> 'langs') = 'array' then array(select jsonb_array_elements_text(p -> 'langs')) end else langs end,
    min_version = case when p ? 'min_version' then (p ->> 'min_version')::int else min_version end,
    max_version = case when p ? 'max_version' then (p ->> 'max_version')::int else max_version end,
    user_ids = case when p ? 'user_ids' then case when jsonb_typeof(p -> 'user_ids') = 'array' then array(select jsonb_array_elements_text(p -> 'user_ids')::uuid) end else user_ids end
  where id = v_id;
  perform admin_log('save_offer', v_id::text, p);
  return v_id;
end $$;

-- 6. grants: admin RPCs callable by signed-in users (assert_admin decides) --------------------------
do $$
declare f text;
begin
  foreach f in array array['assert_admin()', 'admin_overview()', 'admin_users(text,text,int,int)', 'admin_user(uuid)',
    'admin_scan_stats(int)', 'admin_groups(int,int)', 'admin_version_counts(text)', 'admin_list_campaigns()', 'admin_list_offers()', 'admin_config()',
    'admin_audit_log(int)', 'admin_set_ban(uuid,boolean,text)', 'admin_reset_scans(uuid)', 'admin_update_config(jsonb,text)',
    'admin_save_campaign(jsonb)', 'admin_save_offer(jsonb)'] loop
    execute format('revoke all on function public.%s from public, anon', f);
    execute format('grant execute on function public.%s to authenticated', f);
  end loop;
end $$;
