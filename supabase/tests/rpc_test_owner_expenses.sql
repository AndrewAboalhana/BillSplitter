\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;
insert into auth.users (id, email, raw_user_meta_data) values
 ('00000000-0000-0000-0000-0000000007d1','o1@x.com','{"display_name":"Owner"}'), ('00000000-0000-0000-0000-0000000007d2','o2@x.com','{"display_name":"Mem"}');
do $$
declare a uuid := '00000000-0000-0000-0000-0000000007d1'; b uuid := '00000000-0000-0000-0000-0000000007d2';
  g uuid; code text; ma uuid; mb uuid; r text;
begin
  perform pg_temp.as_user(a); g := create_group('Owner exp'); code := create_invite(g);
  perform pg_temp.as_user(b); perform join_group(code);
  select id into ma from group_members where group_id = g and user_id = a;
  select id into mb from group_members where group_id = g and user_id = b;
  begin
    perform create_expense_multi(g, 'x', 1000, jsonb_build_array(jsonb_build_object('member_id', mb, 'paid_cents', 1000)), jsonb_build_array(jsonb_build_object('member_id', mb, 'share_cents', 1000)));
    assert false, 'member blocked';
  exception when others then assert sqlerrm = 'forbidden', sqlerrm; end;
  perform pg_temp.as_user(a);
  r := remove_member(g, mb); assert r = 'deleted', r;
  assert not exists (select 1 from group_members where id = mb), 'gone';
  raise notice 'OWNER_EXPENSE_TESTS_PASSED';
end $$;
