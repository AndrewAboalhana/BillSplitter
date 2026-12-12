\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;
insert into auth.users (id, email) values ('00000000-0000-0000-0000-0000000008c1','p1@x.com'), ('00000000-0000-0000-0000-0000000008c2','p2@x.com');
do $$
declare a uuid := '00000000-0000-0000-0000-0000000008c1'; b uuid := '00000000-0000-0000-0000-0000000008c2';
begin
  perform pg_temp.as_user(a);
  perform register_push_token('tok_aaaaaaaaaaaaaaaaaaaaaaaa', 'android');
  perform register_push_token('tok_aaaaaaaaaaaaaaaaaaaaaaaa', 'android');
  assert (select count(*) from device_tokens where user_id = a) = 1, 'idempotent';
  perform pg_temp.as_user(b);
  perform register_push_token('tok_aaaaaaaaaaaaaaaaaaaaaaaa', 'android');
  assert (select user_id from device_tokens where token = 'tok_aaaaaaaaaaaaaaaaaaaaaaaa') = b, 'moves to new user';
  begin perform register_push_token('short', 'android'); assert false, 'short token';
  exception when others then assert sqlerrm = 'invalid', sqlerrm; end;
  raise notice 'PUSH_TOKEN_TESTS_PASSED';
end $$;
