-- Admin controls: settings drive limits, non-admins refused, group lock blocks writes, device blocks, scan adjust.
do $$
declare a uuid := gen_random_uuid(); u uuid := gen_random_uuid(); g uuid; ok boolean; mb uuid; v int;
begin
  insert into auth.users (id, email) values (a, 'ac-a@x.com'), (u, 'ac-u@x.com');
  update profiles set is_admin = true where id = a;
  perform set_config('request.jwt.claim.sub', u::text, false);
  begin perform admin_settings_set('scan_limit_free', '5'); ok := false; exception when others then ok := sqlerrm = 'not_admin'; end;
  assert ok, 'settings admin-only';
  g := create_group('Lockable');
  perform set_config('request.jwt.claim.sub', a::text, false);
  assert scan_daily_limit() = 3, 'default free limit';
  perform admin_settings_set('scan_limit_free', '5');
  assert scan_daily_limit() = 5, 'free limit from settings';
  begin perform admin_settings_set('integrity_mode', '"nope"'); ok := false; exception when others then ok := sqlerrm = 'bad_value'; end;
  assert ok, 'bad integrity mode rejected';
  perform admin_settings_set('integrity_mode', '"enforce"');
  assert runtime_settings() ->> 'integrity_mode' = 'enforce', 'runtime mode';
  -- group lock
  assert group_is_writable(g, u), 'writable before lock';
  perform admin_lock_group(g, true);
  assert not group_is_writable(g, u), 'locked';
  assert (admin_group(g) ->> 'locked')::boolean, 'detail shows lock';
  perform admin_lock_group(g, false);
  -- devices
  perform log_integrity_event(u, 'device-xyz-1234567890', 'android', 'play_device', false);
  assert jsonb_array_length(admin_integrity(7) -> 'recent') = 1, 'integrity event listed';
  perform admin_block_device(encode(extensions.digest('device-xyz-1234567890', 'sha256'), 'hex'), true, 'abuse');
  assert is_device_blocked('device-xyz-1234567890'), 'device blocked';
  -- scans
  v := admin_adjust_scans(u, -2); assert v = 2, 'used 2';
  v := admin_adjust_scans(u, 5);  assert v = 0, 'given back, floor 0';
  perform admin_force_logout(u);
  perform admin_settings_set('scan_limit_free', '3');
end $$;
