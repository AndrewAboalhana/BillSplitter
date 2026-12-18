-- Admin v2: the dashboard needs fields added after 20261218150000_admin.sql was first pushed
-- (scans by hour, limit breakdown, top sources, version counts). Safe to run again: create or replace.
-- Created by Andrew Abo Alhana — AA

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

create or replace function public.admin_version_counts(p_platform text) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform assert_admin();
  return (select coalesce(jsonb_object_agg(app_version, n), '{}') from (select app_version, count(*) n from profiles
    where platform = p_platform and app_version is not null and last_seen_at >= now() - interval '30 days' group by app_version) v);
end $$;

revoke all on function public.admin_version_counts(text) from public, anon;
grant execute on function public.admin_version_counts(text) to authenticated;
