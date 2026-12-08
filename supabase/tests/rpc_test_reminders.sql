\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;
insert into auth.users (id, email, raw_user_meta_data) values
 ('00000000-0000-0000-0000-0000000006e1','r1@x.com','{"display_name":"Rami"}'), ('00000000-0000-0000-0000-0000000006e2','r2@x.com','{"display_name":"Sami"}');
do $$
declare a uuid := '00000000-0000-0000-0000-0000000006e1'; b uuid := '00000000-0000-0000-0000-0000000006e2';
  g uuid; code text; ma uuid; mb uuid;
begin
  perform pg_temp.as_user(a); g := create_group('Remind'); code := create_invite(g);
  perform pg_temp.as_user(b); perform join_group(code);
  select id into ma from group_members where group_id = g and user_id = a;
  select id into mb from group_members where group_id = g and user_id = b;
  perform pg_temp.as_user(a);
  perform create_expense_multi(g, 'Lunch', 20000,
    jsonb_build_array(jsonb_build_object('member_id', ma, 'paid_cents', 20000)),
    jsonb_build_array(jsonb_build_object('member_id', ma, 'share_cents', 10000), jsonb_build_object('member_id', mb, 'share_cents', 10000)));
  assert send_reminders(g) = 1, 'remind all → b';
  assert send_reminders(g) = 0, 'once a day';
  assert send_reminders(g, mb) = 0, 'single also limited';
  assert (select body_ar from notifications where user_id = b and kind = 'reminder') like 'عليك 100.00%', 'body';
  raise notice 'REMINDER_TESTS_PASSED';
end $$;
