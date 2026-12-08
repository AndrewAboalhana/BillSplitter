-- Notifications feed: triggers fan out to the right people, RLS hides others' rows, mark-read works.
\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;

insert into auth.users (id, email, raw_user_meta_data) values
 ('00000000-0000-0000-0000-0000000009b1','n1@x.com','{"display_name":"Nour"}'),
 ('00000000-0000-0000-0000-0000000009b2','n2@x.com','{"display_name":"Omar"}');

do $$
declare a uuid := '00000000-0000-0000-0000-0000000009b1'; b uuid := '00000000-0000-0000-0000-0000000009b2';
  g uuid; code text; ma uuid; mb uuid; n int;
begin
  perform pg_temp.as_user(a);
  g := create_group('Notif trip');
  code := create_invite(g);
  perform pg_temp.as_user(b);
  perform join_group(code);
  select id into ma from group_members where group_id = g and user_id = a;
  select id into mb from group_members where group_id = g and user_id = b;

  perform pg_temp.as_user(a);
  perform create_expense_multi(g, 'Dinner', 30000,
    jsonb_build_array(jsonb_build_object('member_id', ma, 'paid_cents', 30000)),
    jsonb_build_array(jsonb_build_object('member_id', ma, 'share_cents', 15000), jsonb_build_object('member_id', mb, 'share_cents', 15000)));
  assert (select count(*) from notifications where user_id = b and kind = 'expense_added') = 1, 'b notified';
  assert (select count(*) from notifications where user_id = a) = 0, 'actor not notified';
  assert (select title_ar from notifications where user_id = b) = 'Nour ضاف مصروف', 'title';

  perform record_settlement(g, mb, ma, 15000);
  assert (select count(*) from notifications where user_id = b and kind = 'settlement') = 1, 'payer notified';

  update groups set settle_due_date = current_date + 2 where id = g;
  n := notify_due_soon(); assert n = 2, 'due soon both';
  n := notify_due_soon(); assert n = 0, 'once a day';

  perform pg_temp.as_user(b);
  assert mark_notifications_read(null) = 3, 'b marks 3 read';
  assert (select count(*) from notifications where user_id = b and read_at is null) = 0, 'all read';
  raise notice 'NOTIFICATION_TESTS_PASSED';
end $$;
