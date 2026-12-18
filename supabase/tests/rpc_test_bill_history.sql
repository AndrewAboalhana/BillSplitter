-- bill_history: own rows only, upsert by local id, delete one / all, size cap.
do $$
declare a uuid := gen_random_uuid(); b uuid := gen_random_uuid();
begin
  insert into auth.users (id, email, raw_user_meta_data) values (a, 'bh-a@x.com', '{}'), (b, 'bh-b@x.com', '{}');
  perform set_config('request.jwt.claim.sub', a::text, false);
  perform save_bill_history(1, 1700000000000, '{"total":10}');
  perform save_bill_history(1, 1700000000000, '{"total":12}');
  perform save_bill_history(2, 1700000000000, '{"total":5}');
  assert (select count(*) from list_bill_history()) = 2, 'two bills';
  assert (select payload->>'total' from list_bill_history() where local_id = 1) = '12', 'upsert';
  perform set_config('request.jwt.claim.sub', b::text, false);
  assert (select count(*) from list_bill_history()) = 0, 'b sees none of a';
  perform set_config('request.jwt.claim.sub', a::text, false);
  perform delete_bill_history(1);
  assert (select count(*) from list_bill_history()) = 1, 'one deleted';
  perform delete_bill_history(null);
  assert (select count(*) from list_bill_history()) = 0, 'cleared';
  begin
    perform save_bill_history(3, 1700000000000, jsonb_build_object('x', repeat('y', 9000)));
    assert false, 'expected too_large';
  exception when others then assert sqlerrm = 'too_large', sqlerrm; end;
end $$;
