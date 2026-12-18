\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;
insert into auth.users (id, email, raw_user_meta_data) values
 ('00000000-0000-0000-0000-0000000004a1','v1@x.com','{"display_name":"Karim"}'), ('00000000-0000-0000-0000-0000000004a2','v2@x.com','{}');
do $$
declare a uuid := '00000000-0000-0000-0000-0000000004a1'; b uuid := '00000000-0000-0000-0000-0000000004a2'; g uuid; code text; r jsonb;
begin
  perform pg_temp.as_user(a); g := create_group('Inv'); code := create_invite(g);
  perform pg_temp.as_user(b); r := preview_invite(code);
  assert r->>'inviter_name' = 'Karim', r::text;
  raise notice 'INVITER_TESTS_PASSED';
end $$;
