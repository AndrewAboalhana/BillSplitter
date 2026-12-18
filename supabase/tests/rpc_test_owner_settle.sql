-- Run after all migrations. Raises on first failure.
\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;

insert into auth.users (id, email, raw_user_meta_data) values
 ('00000000-0000-0000-0000-0000000000f6','f@x.com','{"display_name":"Farah"}'),
 ('00000000-0000-0000-0000-0000000000a7','g@x.com','{"display_name":"Gad"}');

do $$
declare f uuid := '00000000-0000-0000-0000-0000000000f6'; gd uuid := '00000000-0000-0000-0000-0000000000a7';
  g uuid; code text; r jsonb; mf uuid; mg uuid;
begin
  perform pg_temp.as_user(f);
  g := create_group('Owner settle');
  code := create_invite(g);
  perform pg_temp.as_user(gd);
  r := join_group(code); assert (r->>'ok')::boolean, 'join';
  select id into mf from group_members where group_id=g and user_id=f;
  select id into mg from group_members where group_id=g and user_id=gd;

  -- a plain member cannot record a settlement, not even their own payment
  begin perform record_settlement(g, mg, mf, 500); assert false, 'member should be blocked';
  exception when others then assert sqlerrm='forbidden', sqlerrm; end;
  assert (select count(*) from settlements where group_id=g)=0, 'nothing recorded';

  -- the owner can
  perform pg_temp.as_user(f);
  perform record_settlement(g, mg, mf, 500);
  assert (select count(*) from settlements where group_id=g)=1, 'owner recorded';
  raise notice 'OWNER_SETTLE_TESTS_PASSED';
end $$;
