\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;
create or replace function pg_temp.fails(q text, code text) returns boolean language plpgsql as $$
begin execute q; return false; exception when others then if sqlerrm = code then return true; end if; raise notice 'got %', sqlerrm; return false; end $$;
do $$
declare a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); d uuid := gen_random_uuid(); x uuid := gen_random_uuid();
  g uuid; code text; ma uuid; mb uuid; md uuid; mm uuid; c uuid; o jsonb;
begin
  insert into auth.users (id, email, raw_user_meta_data) values (a, 'sc1@x.com', '{"display_name":"Andrew"}'), (b, 'sc2@x.com', '{"display_name":"Sara"}'),
    (d, 'sc3@x.com', '{"display_name":"Omar"}'), (x, 'sc4@x.com', '{"display_name":"Stranger"}');
  perform pg_temp.as_user(b); g := create_group('Sahel'); code := create_invite(g); mm := add_ghost_member(g, 'Mina'); -- Sara owns it
  perform pg_temp.as_user(a); perform join_group(code);
  perform pg_temp.as_user(d); perform join_group(code);
  select id into ma from group_members where group_id = g and user_id = a;
  select id into mb from group_members where group_id = g and user_id = b;
  select id into md from group_members where group_id = g and user_id = d;
  -- Sara paid 300 for Andrew, Omar and herself.
  perform pg_temp.as_user(b);
  perform create_expense(g, 'Lunch', 30000, mb, jsonb_build_array(jsonb_build_object('member_id', ma, 'share_cents', 10000),
    jsonb_build_object('member_id', mb, 'share_cents', 10000), jsonb_build_object('member_id', md, 'share_cents', 10000)));

  -- Say "I paid": nothing changes until Sara answers.
  perform pg_temp.as_user(a);
  assert pg_temp.fails(format('select claim_payment(%L,%L,10001)', g, mb), 'balance_changed'), 'not more than I owe';
  assert pg_temp.fails(format('select claim_payment(%L,%L,0)', g, mb), 'invalid_amount'), 'zero';
  assert pg_temp.fails(format('select claim_payment(%L,%L,100)', g, ma), 'invalid_member'), 'not to myself';
  assert claim_payment(g, mb, 10000) = 'pending', 'waits';
  assert claim_payment(g, mb, 10000) = 'pending', 'second tap is harmless';
  select id into c from settlement_claims where group_id = g;
  assert (select count(*) from settlement_claims where group_id = g) = 1, 'one claim';
  assert (select balance_cents from get_group_balances(g) where user_id = a) = -10000, 'balance unchanged';
  assert (select count(*) from notifications where user_id = b and kind = 'payment_claim' and data ->> 'route' = 'settle') = 1, 'Sara is asked once';
  assert nudge_claim(c) = false, 'already asked today';
  update settlement_claims set notified_on = current_date - 1 where id = c;
  assert nudge_claim(c) and not nudge_claim(c), 'once a day';

  -- Only Sara may answer; a stranger sees nothing.
  assert pg_temp.fails(format('select respond_claim(%L,true)', c), 'forbidden'), 'payer cannot confirm';
  perform pg_temp.as_user(d);
  assert pg_temp.fails(format('select respond_claim(%L,true)', c), 'forbidden'), 'other member cannot confirm';
  perform cancel_claim(c); assert (select status from settlement_claims where id = c) = 'pending', 'other member cannot cancel';
  perform pg_temp.as_user(x);
  assert settle_overview() = '[]'::jsonb, 'stranger: empty';
  assert pg_temp.fails(format('select claim_payment(%L,%L,100)', g, mb), 'forbidden'), 'stranger';
  assert pg_temp.fails(format('select mark_received(%L,%L,100)', g, ma), 'forbidden'), 'stranger 2';

  -- Not received → Andrew is told and can say it again.
  perform pg_temp.as_user(b);
  o := settle_overview() -> 0;
  assert jsonb_array_length(o -> 'claims') = 1 and jsonb_array_length(o -> 'members') = 4 and (o ->> 'i_own')::boolean, 'overview';
  perform respond_claim(c, false);
  assert (select count(*) from notifications where user_id = a and kind = 'payment_rejected') = 1, 'told';
  assert (select balance_cents from get_group_balances(g) where user_id = a) = -10000, 'still owes';
  perform pg_temp.as_user(a); assert claim_payment(g, mb, 10000) = 'pending', 'again';
  select id into c from settlement_claims where group_id = g and status = 'pending';

  -- Received → recorded once, even on a double tap.
  perform pg_temp.as_user(b); perform respond_claim(c, true); perform respond_claim(c, true);
  assert (select count(*) from settlements where group_id = g) = 1, 'one settlement';
  assert (select balance_cents from get_group_balances(g) where user_id = a) = 0, 'settled';
  assert (select title_ar from notifications where user_id = a and kind = 'settlement') = 'تم تأكيد استلام 100.00', 'payer told';

  -- "Got it" straight away also closes a waiting claim.
  perform pg_temp.as_user(d); perform claim_payment(g, mb, 4000);
  perform pg_temp.as_user(b);
  assert pg_temp.fails(format('select mark_received(%L,%L,10001)', g, md), 'balance_changed'), 'not more than owed';
  perform mark_received(g, md, 10000);
  assert not exists (select 1 from settlement_claims where group_id = g and status = 'pending'), 'claim closed';
  assert (select balance_cents from get_group_balances(g) where user_id = b) = 0, 'all square';

  -- Paying a name-only member is recorded at once and the owner hears about it.
  perform create_expense(g, 'Taxi', 5000, mm, jsonb_build_array(jsonb_build_object('member_id', ma, 'share_cents', 5000)));
  perform pg_temp.as_user(a);
  assert claim_payment(g, mm, 5000) = 'recorded', 'no account';
  assert (select count(*) from notifications where user_id = b and kind = 'settlement' and title_ar = 'Andrew دفع لـMina') = 1, 'owner told';

  -- Cancel by the payer.
  perform pg_temp.as_user(b);
  perform create_expense(g, 'Tea', 2000, mb, jsonb_build_array(jsonb_build_object('member_id', ma, 'share_cents', 2000)));
  perform pg_temp.as_user(a); perform claim_payment(g, mb, 2000);
  select id into c from settlement_claims where group_id = g and status = 'pending'; perform cancel_claim(c);
  assert (select status from settlement_claims where id = c) = 'cancelled', 'cancelled';

  -- Reminders lead to the screen; a banned account can't claim; deleting an account isn't blocked.
  perform pg_temp.as_user(b); assert send_reminders(g, ma) = 1, 'reminder';
  assert (select data ->> 'route' from notifications where user_id = a and kind = 'reminder') = 'settle', 'route';
  assert (select (m ->> 'reminded')::boolean from jsonb_array_elements(settle_overview() -> 0 -> 'members') m where m ->> 'id' = ma::text), 'reminded today';
  update profiles set banned = true where id = a;
  perform pg_temp.as_user(a); assert pg_temp.fails(format('select claim_payment(%L,%L,2000)', g, mb), 'banned'), 'banned';
  update profiles set banned = false where id = a; perform claim_payment(g, mb, 2000);
  perform set_config('request.jwt.claim.sub', '', false);
  delete from auth.users where id = b; -- the receiver leaves with a claim waiting
  assert not exists (select 1 from profiles where id = b), 'deletion works';
  raise notice 'SETTLE_CLAIMS_TESTS_PASSED';
end $$;
