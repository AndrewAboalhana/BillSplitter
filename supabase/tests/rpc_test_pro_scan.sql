\set ON_ERROR_STOP on
insert into auth.users (id, email, raw_user_meta_data) values ('00000000-0000-0000-0000-00000000bb0a','s@x.com','{}');
do $$
declare p uuid := '00000000-0000-0000-0000-00000000bb0a'; i int; r record;
begin
  for i in 1..public.scan_daily_limit() loop select * into r from consume_scan_quota(p); assert r.allowed and not r.pro; end loop;
  select * into r from consume_scan_quota(p); assert not r.allowed and r.daily_limit = 3, 'free blocked at 3';
  insert into entitlements values (p,'pro_monthly','active', now()+interval '30 days','h10', now());
  select * into r from consume_scan_quota(p); assert r.allowed and r.pro and r.daily_limit = 30, 'pro limit 30';
  perform set_config('request.jwt.claim.sub', p::text, false);
  assert (select daily_limit from get_scan_quota()) = 30, 'quota shows pro limit';
  raise notice 'PRO_SCAN_TESTS_PASSED';
end $$;
