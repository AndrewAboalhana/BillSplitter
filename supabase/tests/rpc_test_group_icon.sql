\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;
insert into auth.users (id, email) values ('00000000-0000-0000-0000-0000000005f1','i1@x.com');
do $$
declare a uuid := '00000000-0000-0000-0000-0000000005f1'; g uuid;
begin
  perform pg_temp.as_user(a); g := create_group('Icons');
  assert (select icon from groups where id = g) = 'sparkle', 'default';
  perform set_group_icon(g, 'home'); assert (select icon from groups where id = g) = 'home', 'set';
  begin perform set_group_icon(g, 'nope'); assert false, 'bad icon';
  exception when others then assert sqlerrm = 'invalid_icon', sqlerrm; end;
  begin perform remove_push_tokens('x', array['t']); assert false, 'no vault → forbidden';
  exception when others then assert sqlerrm = 'forbidden', sqlerrm; end;
  raise notice 'GROUP_ICON_TESTS_PASSED';
end $$;
