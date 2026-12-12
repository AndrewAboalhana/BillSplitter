\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;

insert into auth.users (id, email, raw_user_meta_data) values
 ('00000000-0000-0000-0000-00000000aa01','h@x.com','{"display_name":"Hana"}'),
 ('00000000-0000-0000-0000-00000000aa02','i@x.com','{"display_name":"Ismail"}');

do $$
declare h uuid := '00000000-0000-0000-0000-00000000aa01'; i uuid := '00000000-0000-0000-0000-00000000aa02';
  g1 uuid; g2 uuid; code text; r jsonb;
begin
  perform pg_temp.as_user(h);
  g1 := create_group('One');
  begin perform create_group('Two'); assert false, 'second create must fail';
  exception when others then assert sqlerrm='group_limit', sqlerrm; end;

  perform pg_temp.as_user(i);
  g2 := create_group('Other'); code := create_invite(g2);
  perform pg_temp.as_user(h);
  r := join_group(code); assert r->>'error'='group_limit', 'join blocked: '||r;
  assert (select count(*) from group_members where user_id=h)=1, 'still one';

  -- leaving frees the slot (row becomes a ghost)
  perform leave_group(g1);
  r := join_group(code); assert (r->>'ok')::boolean, 'join after leave: '||r;
  -- idempotent re-join of the same group is still fine
  r := join_group(code); assert (r->>'already_member')::boolean, 'idempotent';
end $$;
