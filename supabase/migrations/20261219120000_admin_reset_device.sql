-- "صفّر مسح النهارده" must also clear today's device and network counters, because the app shows (and the
-- server enforces) the tighter of account and device. Scan events now remember the hashed device / IP so the
-- reset can find them. Hashes only — never the raw device id or IP.
-- Created by Andrew Abo Alhana — AA

alter table public.scan_events add column if not exists device_hash bytea;
alter table public.scan_events add column if not exists ip_hash text;

create or replace function public.log_scan_event(p_user uuid, p_ok boolean, p_error text, p_items int, p_ms int,
                                                 p_device text, p_ip_hash text) returns void
language sql security definer set search_path = public, extensions as $$
  insert into scan_events (user_id, ok, error, items, ms, device_hash, ip_hash)
  values (p_user, p_ok, left(p_error, 40), p_items, p_ms,
          case when p_device is null then null else digest(p_device, 'sha256') end, p_ip_hash);
$$;
revoke all on function public.log_scan_event(uuid, boolean, text, int, int, text, text) from public, anon, authenticated;
grant execute on function public.log_scan_event(uuid, boolean, text, int, int, text, text) to service_role;

create or replace function public.admin_reset_scans(p_user uuid) returns void
language plpgsql security definer set search_path = public as $$
declare v_dev int; v_ip int;
begin
  perform assert_admin();
  delete from scan_usage where user_id = p_user and day = scan_today();
  delete from scan_device_usage where day = scan_today() and device_hash in
    (select device_hash from scan_events where user_id = p_user and device_hash is not null and at >= now() - interval '2 days');
  get diagnostics v_dev = row_count;
  delete from scan_ip_usage where day = scan_today() and ip_hash in
    (select ip_hash from scan_events where user_id = p_user and ip_hash is not null and at >= now() - interval '2 days');
  get diagnostics v_ip = row_count;
  perform admin_log('reset_scans', p_user::text, jsonb_build_object('devices', v_dev, 'networks', v_ip));
end $$;
