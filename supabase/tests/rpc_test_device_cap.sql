\set ON_ERROR_STOP on
do $$
declare i int; r record;
begin
  assert public.scan_daily_limit() = 3, 'account limit is 3';
  for i in 1..public.scan_device_daily_limit() loop
    select * into r from consume_scan_quota_device('device-aaaaaaaaaaaaaaaa'); assert r.allowed, 'allowed up to the cap';
  end loop;
  select * into r from consume_scan_quota_device('device-aaaaaaaaaaaaaaaa'); assert not r.allowed and r.used = 3, 'blocked after the cap';
  select * into r from consume_scan_quota_device('device-bbbbbbbbbbbbbbbb'); assert r.allowed, 'another device unaffected';
  perform refund_scan_quota_device('device-aaaaaaaaaaaaaaaa');
  select * into r from consume_scan_quota_device('device-aaaaaaaaaaaaaaaa'); assert r.allowed, 'refund frees one';
  select * into r from consume_scan_quota_device('device-aaaaaaaaaaaaaaaa'); assert not r.allowed, 'and only one';
  raise notice 'DEVICE_CAP_TESTS_PASSED';
end $$;
