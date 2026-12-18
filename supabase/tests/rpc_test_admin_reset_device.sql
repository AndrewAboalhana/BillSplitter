-- Admin reset clears the account, device and network counters the user scanned from today.
do $$
declare adm uuid := gen_random_uuid(); u uuid := gen_random_uuid(); other bytea := extensions.digest('other-device-xyz', 'sha256');
begin
  insert into auth.users (id, email, raw_user_meta_data) values (adm, 'adm-rd@x.com', '{}'), (u, 'u-rd@x.com', '{}');
  update profiles set is_admin = true where id = adm;
  insert into scan_usage (user_id, day, count) values (u, scan_today(), 3);
  insert into scan_device_usage (device_hash, day, count) values (extensions.digest('dev-of-u-1234567890', 'sha256'), scan_today(), 3), (other, scan_today(), 3);
  insert into scan_ip_usage (ip_hash, day, count) values ('iph-u', scan_today(), 10);
  perform log_scan_event(u, false, 'limit_account', null, null, 'dev-of-u-1234567890', 'iph-u');
  perform set_config('request.jwt.claim.sub', adm::text, false);
  perform admin_reset_scans(u);
  assert not exists (select 1 from scan_usage where user_id = u and day = scan_today()), 'account reset';
  assert not exists (select 1 from scan_device_usage where device_hash = extensions.digest('dev-of-u-1234567890', 'sha256')), 'device reset';
  assert not exists (select 1 from scan_ip_usage where ip_hash = 'iph-u'), 'ip reset';
  assert exists (select 1 from scan_device_usage where device_hash = other), 'other device untouched';
end $$;
