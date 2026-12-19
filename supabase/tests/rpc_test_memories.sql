\set ON_ERROR_STOP on
insert into auth.users (id, email, raw_user_meta_data) values
  ('00000000-0000-0000-0000-00000000bb0b','m1@x.com','{}'), ('00000000-0000-0000-0000-00000000bb0c','m2@x.com','{}');
do $$
declare a uuid := '00000000-0000-0000-0000-00000000bb0b'; r record; failed boolean := false;
begin
  perform set_config('request.jwt.claim.sub', a::text, false);
  begin perform save_receipt_memory('عشا','christmas','{}','{"total":"100"}');
  exception when others then failed := sqlerrm like '%pro_required%'; end;
  assert failed, 'free cannot save';
  insert into entitlements values (a,'pro_monthly','active', now()+interval '30 days','hm1', now());
  perform save_receipt_memory('عشا','christmas','{"font":"serif"}','{"total":"100"}','كل سنة');
  select * into r from list_receipt_memories();
  assert r.title = 'عشا' and not r.locked and r.data->>'total' = '100', 'pro sees content';
end $$;
do $$
begin
  perform set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-00000000bb0c', false);
  assert (select count(*) from list_receipt_memories()) = 0, 'other user sees nothing';
end $$;
do $$
declare a uuid := '00000000-0000-0000-0000-00000000bb0b'; r record;
begin
  perform set_config('request.jwt.claim.sub', a::text, false);
  update entitlements set expires_at = now() - interval '1 day' where user_id = a;
  select * into r from list_receipt_memories();
  assert r.locked and r.title is null and r.data is null, 'lapsed: locked, content withheld';
  raise notice 'MEMORIES_TESTS_PASSED';
end $$;
