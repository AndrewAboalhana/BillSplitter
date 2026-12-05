\set ON_ERROR_STOP on
do $$
declare i int; ok boolean;
begin
  for i in 1..public.scan_ip_daily_limit() loop
    assert consume_scan_quota_ip('h1'), 'allowed up to the cap';
  end loop;
  assert not consume_scan_quota_ip('h1'), 'blocked after the cap';
  assert consume_scan_quota_ip('h2'), 'another ip unaffected';
  perform refund_scan_quota_ip('h1');
  assert consume_scan_quota_ip('h1'), 'refund frees one';
  assert not consume_scan_quota_ip('h1'), 'and only one';
  raise notice 'IP_CAP_TESTS_PASSED';
end $$;
