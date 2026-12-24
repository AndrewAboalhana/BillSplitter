\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;
do $$
declare a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); g uuid; ma uuid; mb uuid; g1 uuid; g2 uuid; ok boolean; code text;
begin
  insert into auth.users (id, email, raw_user_meta_data) values (a, 'rn1@x.com', '{"display_name":"Owner"}'), (b, 'rn2@x.com', '{"display_name":"Bob"}');
  perform pg_temp.as_user(a); g := create_group('Names'); code := create_invite(g);
  select id into ma from group_members where group_id = g and user_id = a;
  g1 := add_ghost_member(g, 'Fresh'); g2 := add_ghost_member(g, 'Mina'); perform create_invite(g, g2);
  perform pg_temp.as_user(b); perform join_group(code); select id into mb from group_members where group_id = g and user_id = b;
  begin perform remove_member(g, g1); ok := false; exception when others then ok := sqlerrm = 'forbidden'; end; assert ok, 'owner only';
  perform pg_temp.as_user(a);
  assert remove_member(g, g1) = 'deleted', 'no history';
  assert not exists (select 1 from group_members where id = g1), 'row gone';
  perform create_expense(g, 'Lunch', 9000, ma, jsonb_build_array(jsonb_build_object('member_id', ma, 'share_cents', 3000),
    jsonb_build_object('member_id', g2, 'share_cents', 3000), jsonb_build_object('member_id', mb, 'share_cents', 3000)));
  begin perform remove_member(g, g2); ok := false; exception when others then ok := sqlerrm = 'member_has_balance'; end; assert ok, 'still owes';
  assert exists (select 1 from group_invites where ghost_member_id = g2), 'refusal changes nothing';
  perform mark_received(g, g2, 3000);
  assert remove_member(g, g2) = 'removed', 'square → out';
  assert (select removed_at is not null and ghost_name = 'Mina' from group_members where id = g2), 'name kept for old expenses';
  assert not exists (select 1 from group_invites where ghost_member_id = g2), 'claim link gone';
  assert (select sum(balance_cents) from get_group_balances(g)) = 0, 'balances still add up';
  assert remove_member(g, mb) = 'kept_as_name', 'account member who owes: name stays';
  assert (select removed_at is null and user_id is null from group_members where id = mb), 'visible name';
  raise notice 'REMOVE_NAME_ONLY_PASSED';
end $$;
