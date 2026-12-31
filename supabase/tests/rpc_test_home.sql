-- «بيتنا»: closed by default, list, urgent, trips, bills (one payer / shares / private / double pay), the 5-minute job, dashboard keys + labels.
do $$
declare a uuid := gen_random_uuid(); mum uuid := gen_random_uuid(); k uuid := gen_random_uuid(); x uuid := gen_random_uuid(); g uuid; ma uuid; mm uuid; mk uuid;
  j jsonb; i uuid; c text; t uuid; b uuid; b2 uuid; b3 uuid; n int; hr int := extract(hour from now() at time zone 'Africa/Cairo'); d date := cairo_today(); mum_n bigint;
  milk jsonb := '{"key":"milk","ar":"لبن","en":"Milk","place":"grocery","qty":2,"unit":"l"}';
  meds jsonb := '{"key":"medicine","ar":"دوا الضغط","en":"Blood pressure pills","place":"pharmacy","qty":1,"unit":"pc","urgent":true}';
begin
  insert into auth.users (id, email) values (a, 'hm-a@x.com'), (mum, 'hm-m@x.com'), (k, 'hm-k@x.com'), (x, 'hm-x@x.com');
  update profiles set display_name = case id when a then 'Andrew' when mum then 'Mum' when k then 'Karim' else 'Stranger' end where id in (a, mum, k, x);
  delete from admin_settings where key in ('quiet_from', 'quiet_to');
  insert into admin_settings (key, value) values ('quiet_from', '5'), ('quiet_to', '5'), ('home_push_per_day', '20');  -- no quiet hours while testing

  perform set_config('request.jwt.claim.sub', a::text, false);
  g := create_group('Our home');
  insert into group_members (group_id, user_id) values (g, mum), (g, k);
  select id into ma from group_members where group_id = g and user_id = a; select id into mm from group_members where group_id = g and user_id = mum; select id into mk from group_members where group_id = g and user_id = k;

  -- closed by default
  begin perform set_home_group(g, true); assert false; exception when raise_exception then assert sqlerrm = 'feature_off', sqlerrm; end;
  assert get_home_overview() = '[]', 'nothing on Home while closed';
  update app_config set rollouts = rollouts || jsonb_build_object('home_shopping', jsonb_build_object('pct', 0, 'users', jsonb_build_array(a, mum, k)), 'home_bills', jsonb_build_object('pct', 0, 'users', jsonb_build_array(a, mum, k)));
  begin perform shop_add(g, jsonb_build_array(milk)); assert false; exception when raise_exception then assert sqlerrm = 'not_home', sqlerrm; end;
  perform set_home_group(g, true);

  -- list: add, update instead of doubling, bad input
  assert shop_add(g, jsonb_build_array(milk, '{"key":"roumy-cheese","ar":"جبنة رومي","en":"Roumy cheese","place":"grocery","qty":0.25,"unit":"kg","note":"قديمة"}'::jsonb)) = '{"added": 2, "urgent_capped": false}', 'added';
  assert (shop_add(g, jsonb_build_array(milk || '{"qty": 0.5}')) ->> 'added')::int = 0, 'same item is updated';
  j := get_shopping(g);
  assert jsonb_array_length(j -> 'items') = 2 and (j -> 'items' -> 0 ->> 'qty')::numeric = 0.5 and j -> 'items' -> 1 ->> 'note' = 'قديمة' and jsonb_array_length(j -> 'people') = 3, 'list ' || j::text;
  begin perform shop_add(g, jsonb_build_array(milk || '{"unit": "ton"}')); assert false; exception when check_violation then null; end;
  begin perform shop_add(g, jsonb_build_array(milk || '{"qty": 0}')); assert false; exception when check_violation then null; end;
  begin perform shop_add(g, jsonb_build_array(milk || '{"note": "fuck"}')); assert false; exception when raise_exception then assert sqlerrm = 'name_not_allowed'; end;
  begin perform shop_add(g, jsonb_build_array(milk || jsonb_build_object('key', 'c:' || gen_random_uuid()))); assert false; exception when raise_exception then assert sqlerrm = 'invalid_items'; end;

  -- own item with a photo, words
  c := shop_save_custom(g, '  كريمة   لوتس ', 'grocery', 'QUJD');
  assert c = shop_save_custom(g, 'كريمة لوتس', 'attar'), 'same name = same item';
  perform shop_add(g, jsonb_build_array(jsonb_build_object('key', c, 'ar', 'كريمة لوتس', 'en', 'كريمة لوتس', 'place', 'attar', 'qty', 1, 'unit', 'pc')));
  assert get_shop_photos(g, array[c]) ->> c = 'QUJD', 'photo';
  begin perform shop_save_custom(g, 'x', 'grocery', '<svg>'); assert false; exception when check_violation then null; end;
  perform shop_learn_word(g, 'لوتس', c); assert get_shopping(g) -> 'words' ->> 'لوتس' = c, 'word';

  -- a stranger sees and touches nothing
  select id into i from shop_items where group_id = g and item_key = 'milk';
  perform set_config('request.jwt.claim.sub', x::text, false);
  begin perform get_shopping(g); assert false; exception when raise_exception then assert sqlerrm = 'forbidden'; end;
  begin perform shop_got(i, true); assert false; exception when raise_exception then assert sqlerrm = 'forbidden'; end;
  begin perform get_home_bills(g); assert false; exception when raise_exception then assert sqlerrm = 'forbidden'; end;

  -- digest: silent until she stops adding, then ONE notification, and only once
  n := (home_tick() ->> 'digest')::int; assert n = 0, 'too early';
  update shop_items set created_at = now() - interval '11 minutes' where group_id = g;
  n := (home_tick() ->> 'digest')::int; assert n = 2, 'digest to the two others ' || n;
  assert (home_tick() ->> 'digest')::int = 0, 'once';
  assert (select title_ar = 'Andrew ضاف 3 حاجات' and data ->> 'channel' = 'quiet' from notifications where user_id = mum and kind = 'shop_added'), 'digest text';

  -- urgent: at once, medicine never named, repeated once, then the requester is told
  perform set_config('request.jwt.claim.sub', mum::text, false);
  perform shop_add(g, jsonb_build_array(meds));
  select id into i from shop_items where group_id = g and item_key = 'medicine';
  assert (select count(*) = 2 and bool_and(data ->> 'channel' = 'urgent' and data ->> 'tag' = 'item:' || i and title_ar || body_ar not like '%الضغط%' and title_en || body_en not like '%pressure%') from notifications where kind = 'shop_urgent' and group_id = g), 'urgent to the others';
  assert (home_tick() ->> 'urgent')::int = 0, 'not before 30 minutes';
  update shop_items set urgent_at = now() - interval '31 minutes' where id = i;
  assert (home_tick() ->> 'urgent')::int = 1 and (home_tick() ->> 'urgent')::int = 0, 'repeated once';
  update shop_items set urgent_at = now() - interval '61 minutes' where id = i;
  perform home_tick();
  assert (select count(*) = 1 from notifications where user_id = mum and kind = 'shop_answer' and title_ar like '%محدش%'), 'mum told';
  assert (home_tick() ->> 'urgent')::int = 0, 'then silent';
  -- everyone declines -> told at once; then a claim: one winner
  update shop_items set urgent_step = 1, urgent_at = now() where id = i;
  perform set_config('request.jwt.claim.sub', a::text, false); perform shop_decline(i);
  perform set_config('request.jwt.claim.sub', k::text, false); perform shop_decline(i);
  assert (select urgent_step = 3 from shop_items where id = i), 'all declined';
  perform shop_claim(i, true); perform shop_claim(i, true);
  assert (select data ->> 'channel' = 'activity' from notifications where user_id = mum and kind = 'shop_answer' and title_ar = 'Karim هيجيبها'), 'mum hears it';
  assert (select data ->> 'channel' = 'quiet' from notifications where user_id = a and kind = 'shop_answer' and title_ar = 'Karim هيجيبها'), 'andrew silently';
  perform set_config('request.jwt.claim.sub', a::text, false);
  begin perform shop_claim(i, true); assert false; exception when raise_exception then assert sqlerrm = 'already_claimed'; end;
  -- three urgent a day, the fourth is added as a normal item
  perform set_config('request.jwt.claim.sub', mum::text, false);
  perform shop_add(g, jsonb_build_array(meds || '{"key":"u2"}', meds || '{"key":"u3"}'));
  assert (shop_add(g, jsonb_build_array(meds || '{"key":"u4"}')) ->> 'urgent_capped')::boolean, 'cap';
  assert (select not urgent from shop_items where group_id = g and item_key = 'u4'), 'the fourth is a normal item';
  update shop_items set removed_at = now() where group_id = g and item_key in ('u2', 'u3', 'u4');

  -- trip: the others are told once; an item added meanwhile reaches the shopper; my items close into an expense
  perform set_config('request.jwt.claim.sub', k::text, false);
  t := shop_start_trip(g, array['grocery', 'pharmacy'], 10);
  assert (select count(*) = 2 from notifications where kind = 'shop_trip' and group_id = g and body_ar like '%10%'), 'trip push';
  perform set_config('request.jwt.claim.sub', a::text, false);
  perform shop_add(g, '[{"key":"yoghurt","ar":"زبادي","en":"Yoghurt","place":"grocery","qty":6,"unit":"pc"}]');
  assert (select count(*) = 1 from notifications where user_id = k and kind = 'shop_added' and title_ar = 'Andrew: زبادي'), 'shopper told';
  perform shop_swap((select id from shop_items where group_id = g and item_key = 'roumy-cheese'), '{"key":"cheddar","ar":"شيدر","en":"Cheddar","place":"grocery","qty":0.5,"unit":"kg"}', false);
  assert exists (select 1 from shop_items where group_id = g and item_key = 'cheddar' and qty = 0.5), 'swapped';
  -- the shopper asks whoever wanted it; the answer swaps the item and comes back
  perform set_config('request.jwt.claim.sub', k::text, false);
  perform shop_swap((select id from shop_items where group_id = g and item_key = 'cheddar'), '{"key":"gouda","ar":"جودة","en":"Gouda","place":"grocery","qty":0.5,"unit":"kg"}', true);
  assert (select ask_with ->> 'key' = 'gouda' and item_key = 'cheddar' from shop_items where group_id = g and ask_by = k), 'asked, not swapped';
  begin perform shop_answer_swap((select id from shop_items where group_id = g and item_key = 'cheddar'), true); assert false; exception when raise_exception then assert sqlerrm = 'forbidden', 'not by the asker'; end;
  perform set_config('request.jwt.claim.sub', a::text, false);
  perform shop_answer_swap((select id from shop_items where group_id = g and item_key = 'cheddar'), true);
  perform shop_answer_swap((select id from shop_items where group_id = g and item_key = 'gouda'), false);  -- a late second tap does nothing
  assert (select ask_with is null from shop_items where group_id = g and item_key = 'gouda') and exists (select 1 from notifications where user_id = k and title_ar = 'Andrew: ماشي، هات جودة'), 'answered';
  update shop_items set item_key = 'cheddar' where group_id = g and item_key = 'gouda';
  perform set_config('request.jwt.claim.sub', k::text, false);
  perform shop_got(i, true); perform shop_got((select id from shop_items where group_id = g and item_key = 'cheddar'), true);
  assert (select count(*) = 2 from jsonb_array_elements(get_shopping(g) -> 'items') q where (q ->> 'got')::boolean), 'ticked items stay until the trip ends';
  perform set_config('request.jwt.claim.sub', a::text, false);
  begin perform shop_end_trip(t, 1000, true); assert false; exception when raise_exception then assert sqlerrm = 'forbidden', 'only the shopper'; end;
  perform set_config('request.jwt.claim.sub', k::text, false);
  assert shop_end_trip(t, 10000, true) is not null and shop_end_trip(t, 10000, true) is null, 'one expense, not two';
  assert (select sum(share_cents) = 10000 and max(share_cents) - min(share_cents) <= 1 and count(*) = 3 from expense_splits s join expenses e on e.id = s.expense_id where e.group_id = g and e.title = 'طلبات البيت'), 'equal shares';
  assert (select count(*) = 0 from jsonb_array_elements(get_shopping(g) -> 'items') q where (q ->> 'got')::boolean), 'gone after the trip';
  i := (select id from shop_items where group_id = g and item_key = 'milk'); perform shop_remove(i); perform shop_restore(i);
  assert (select removed_at is null from shop_items where id = i), 'undo';

  -- rhythm: milk every 4 days, last bought 4 days ago -> due; "still have it" stretches it
  perform shop_got(i, true);
  update shop_items set got_at = now() - interval '4 days', created_at = now() - interval '5 days' where id = i;
  insert into shop_items (group_id, item_key, name_ar, name_en, place, qty, unit, added_by, got_at, created_at, announced)
    select g, 'milk', 'لبن', 'Milk', 'grocery', 1, 'l', mum, now() - make_interval(days => q), now() - make_interval(days => q + 1), true from unnest(array[8, 12, 30]) q;
  assert (select times = 4 and gap = 4 and due from shop_rhythm(g) where item_key = 'milk'), 'due, the odd 18-day gap is ignored';
  assert not (select due from shop_rhythm(g) where item_key = 'cheddar'), 'bought once: no guess';
  update admin_settings set value = to_jsonb(20) where key = 'home_push_per_day';
  insert into admin_settings (key, value) values ('suggest_hour', to_jsonb(hr)), ('shop_remind_hour', to_jsonb((hr + 5) % 24)), ('bill_hour', to_jsonb((hr + 12) % 24)) on conflict (key) do update set value = excluded.value;
  assert (home_tick() ->> 'suggest')::int = 1 and (home_tick() ->> 'suggest')::int = 0, 'suggested once';
  assert (select body_ar like '%لبن%' and data -> 'keys' = '["milk"]' from notifications where kind = 'shop_suggest' and group_id = g), 'names it';
  perform set_config('request.jwt.claim.sub', (select user_id::text from shop_suggestions where group_id = g), false);
  perform shop_answer_suggestion(g, array['milk'], true);
  assert not (select due from shop_rhythm(g) where item_key = 'milk') and (select answer = 'have' from shop_suggestions where group_id = g), 'still have it';
  update shop_pace set not_before = d; assert not (select due from shop_rhythm(g) where item_key = 'milk'), 'and the next guess is later (5 days, not 4)';

  -- reminder of what is left: not the same day, then once, then every 2 days, then "still needed?"
  update admin_settings set value = to_jsonb(hr) where key = 'shop_remind_hour';
  update shop_items set created_at = now() where group_id = g and got_at is null;
  assert (home_tick() ->> 'remind')::int = 0, 'not on the first day';
  update shop_items set created_at = now() - interval '1 day' where group_id = g and got_at is null and removed_at is null;
  n := (home_tick() ->> 'remind')::int; assert n = 3 and (home_tick() ->> 'remind')::int = 0, 'one each ' || n;
  update shop_items set reminded_on = d - 1 where group_id = g; assert (home_tick() ->> 'remind')::int = 0, 'not daily';
  update shop_items set reminded_on = d - 2, reminds = 3 where group_id = g; perform home_tick();
  assert exists (select 1 from notifications where group_id = g and title_ar = 'لسه محتاجينها؟'), 'asks';
  update shop_items set reminded_on = d - 9 where group_id = g; assert (home_tick() ->> 'remind')::int = 0, 'then stops';
  -- a weekly item comes back once
  insert into shop_items (group_id, item_key, name_ar, name_en, place, qty, unit, weekly, added_by, got_at, created_at, announced) values (g, 'rice', 'رز', 'Rice', 'grocery', 5, 'kg', true, mum, now() - interval '7 days', now() - interval '8 days', true);
  perform home_tick(); perform home_tick();
  assert (select count(*) = 1 from shop_items where group_id = g and item_key = 'rice' and got_at is null), 'weekly';

  -- ---------------------------------------------------------- bills
  perform set_config('request.jwt.claim.sub', mum::text, false);
  b := save_home_bill(g, jsonb_build_object('kind', 'elec', 'name', 'الكهربا', 'cents', 56000, 'due', d + 1, 'monthly', true, 'shared', false, 'only_us', false, 'auto', true, 'people', jsonb_build_array(ma, mk)));
  assert (select count(*) = 2 from notifications where kind = 'bill_new' and group_id = g), 'both hear about it';
  update home_bills set due_on = date '2027-01-31', anchor_day = 31 where id = b;
  -- anyone may pay: claim, other can't claim, first payment closes it for both, the old screen can't pay again
  perform set_config('request.jwt.claim.sub', a::text, false); perform claim_home_bill(b, 1, true);
  perform set_config('request.jwt.claim.sub', k::text, false);
  begin perform claim_home_bill(b, 1, true); assert false; exception when raise_exception then assert sqlerrm = 'already_claimed'; end;
  perform set_config('request.jwt.claim.sub', a::text, false);
  assert pay_home_bill(b, 1, 56000) = '{"closed": true, "next_due": "2027-02-28"}', 'closed, february';
  perform set_config('request.jwt.claim.sub', k::text, false);
  begin perform pay_home_bill(b, 1, 56000); assert false; exception when raise_exception then assert sqlerrm = 'already_paid'; end;
  assert pay_home_bill(b, 2, 60000, true) ->> 'next_due' = '2027-03-31', 'the 31st again';
  assert (select count(*) = 2 and sum(share_cents) = 60000 from expense_splits s join expenses e on e.id = s.expense_id where e.group_id = g and e.title = 'الكهربا'), 'split between the two on it';
  assert (select prev_cents = 60000 and claimed_by is null and cycle = 3 from home_bills where id = b), 'reset';
  assert jsonb_array_length(get_home_bills(g) -> 'done') = 2, 'paid list';

  -- a share each: closes with the last share; nobody pays twice; the amount is locked once somebody paid
  b2 := save_home_bill(g, jsonb_build_object('kind', 'school', 'name', 'الدروس', 'cents', 100001, 'due', d, 'monthly', false, 'shared', true, 'only_us', false, 'auto', true, 'people', jsonb_build_array(ma, mk)));
  assert not (pay_home_bill(b2, 1, 50001) ->> 'closed')::boolean, 'half';
  begin perform pay_home_bill(b2, 1, 50001); assert false; exception when raise_exception then assert sqlerrm = 'already_paid'; end;
  begin perform save_home_bill(g, jsonb_build_object('id', b2, 'kind', 'school', 'name', 'x', 'cents', 5, 'due', d, 'monthly', false, 'shared', true, 'only_us', false, 'auto', true, 'people', jsonb_build_array(ma, mk))); assert false; exception when raise_exception then assert sqlerrm = 'part_paid'; end;
  begin perform claim_home_bill(b2, 1, true); assert false; exception when raise_exception then assert sqlerrm = 'forbidden'; end;
  perform set_config('request.jwt.claim.sub', mum::text, false);
  begin perform pay_home_bill(b2, 1, 50000); assert false; exception when raise_exception then assert sqlerrm = 'invalid_member', 'mum has no share'; end;
  begin perform pay_home_bill(b2, 1, 50000, false, mk); assert false; exception when raise_exception then assert sqlerrm = 'already_paid', sqlerrm; end;
  assert (pay_home_bill(b2, 1, 50000, false, ma) ->> 'closed')::boolean, 'recorded for andrew by mum';
  assert (select closed_at is not null from home_bills where id = b2), 'one time only: gone';

  -- private: only its people and its creator; never split, no amount in the push
  perform set_config('request.jwt.claim.sub', a::text, false);
  b3 := save_home_bill(g, jsonb_build_object('kind', 'inst', 'name', 'القسط', 'cents', 150000, 'due', d, 'monthly', true, 'shared', false, 'only_us', true, 'auto', true, 'people', jsonb_build_array(mm)));
  perform nudge_home_bill(b3);
  assert (select body_ar not like '%1500%' from notifications where user_id = mum and kind = 'bill_due'), 'no amount';
  begin perform nudge_home_bill(b3); assert false; exception when raise_exception then assert sqlerrm = 'already_nudged'; end;
  begin perform pay_home_bill(b3, 1, 150000, true); assert false; exception when raise_exception then assert sqlerrm = 'private_bill'; end;
  perform set_config('request.jwt.claim.sub', k::text, false);
  assert not exists (select 1 from jsonb_array_elements(get_home_bills(g) -> 'bills') q where q ->> 'id' = b3::text), 'karim does not see it';
  begin perform pay_home_bill(b3, 1, 5); assert false; exception when raise_exception then assert sqlerrm = 'not_found'; end;
  assert (get_home_overview() -> 0 -> 'bill' ->> 'id') is distinct from b3::text, 'nor on Home';

  -- automatic: 3 days before, on the day, then every 3 days while late; to whoever still has to pay, once
  update home_bills set auto_remind = false where group_id = g;
  update admin_settings set value = to_jsonb(least(hr, 21)) where key = 'bill_hour';
  if hr >= 0 and hr <= 23 then
    update home_bills set auto_remind = true, due_on = d + 3, auto_on = null, nudged_on = null where id = b;
    assert (home_tick() ->> 'bills')::int = 2 and (home_tick() ->> 'bills')::int = 0, 'before';
    update home_bills set due_on = d + 2, auto_on = null where id = b; assert (home_tick() ->> 'bills')::int = 0, 'not in between';
    update home_bills set due_on = d - 3, auto_on = null, claimed_by = mk where id = b; assert (home_tick() ->> 'bills')::int = 1, 'late, only who claimed it';
    update home_bills set auto_on = null, late_count = 4 where id = b; assert (home_tick() ->> 'bills')::int = 0, 'gives up';
  end if;
  -- "tonight" waits; a paid bill sends nothing
  perform set_config('request.jwt.claim.sub', mum::text, false);
  update home_bills set nudged_on = null, claimed_by = null, auto_remind = false where id = b;
  perform nudge_home_bill(b, 'due_day'); update home_bill_nudges set send_at = now(), sent = false where bill_id = b;
  update home_bills set cycle = cycle + 1 where id = b; assert (home_tick() ->> 'bills')::int = 0, 'stale nudge';
  perform remove_home_bill(b); perform remove_home_bill(b, true); assert (select closed_at is null from home_bills where id = b), 'undo';

  -- caps + switches
  update admin_settings set value = '0' where key = 'home_push_per_day';
  update shop_items set reminded_on = null, reminds = 0, created_at = now() - interval '2 days' where group_id = g and got_at is null;
  assert (home_tick() ->> 'remind')::int = 0, 'daily cap';
  -- AI helper: counted per person per day, a failed try comes back, closed when the flag or the budget says so
  assert ai_items_begin(a, g) = 'feature_off', 'closed until opened';
  update app_config set rollouts = rollouts || jsonb_build_object('home_ai', jsonb_build_object('pct', 0, 'users', jsonb_build_array(a)));
  assert ai_items_begin(a, g) = 'ok' and ai_items_begin(mum, g) = 'feature_off' and ai_items_begin(a, gen_random_uuid()) = 'forbidden', 'only who it is open for, in their own group';
  perform ai_items_end(a, true, 1000000, 0);
  assert ai_spend_today_usd() >= 0.29, 'counts toward the daily budget';
  for n in 1..9 loop perform ai_items_begin(a, g); end loop;
  assert ai_items_begin(a, g) = 'ai_items_limit', 'ten a day';
  perform ai_items_end(a, false, 0, 0);
  assert ai_items_begin(a, g) = 'ok', 'a failed try comes back';
  update app_config set rollouts = rollouts || '{"home_ai": {"pct": 0, "users": []}}';
  assert get_home_prefs() = '{"urgent":true,"items":true,"bills":true,"suggest":true}', 'all on until changed';
  perform set_home_prefs(false, false, true, true);
  assert get_home_prefs() = '{"urgent":false,"items":false,"bills":true,"suggest":true}', 'kept';
  assert not home_notify(mum, g, 'home_shopping', 'urgent', 'shop_urgent', 'x', 'x', '', '', '{}', 'urgent') and home_notify(mum, g, 'home_bills', 'bills', 'bill_due', 'x', 'x', '', '', '{}', 'activity'), 'my switches';
  assert not home_notify(x, g, 'home_shopping', 'urgent', 'shop_urgent', 'x', 'x', '', '', '{}', 'urgent'), 'not to someone the feature is closed for';
  update admin_settings set value = to_jsonb(hr) where key = 'quiet_from'; update admin_settings set value = to_jsonb((hr + 1) % 24) where key = 'quiet_to';
  perform home_notify(k, g, 'home_bills', 'bills', 'bill_due', 'quiet?', 'x', '', '', '{}', 'activity'); perform home_notify(k, g, 'home_shopping', 'urgent', 'shop_urgent', 'loud?', 'x', '', '', '{}', 'urgent');
  assert (select data ->> 'channel' from notifications where title_ar = 'quiet?') = 'quiet' and (select data ->> 'channel' from notifications where title_ar = 'loud?') = 'urgent', 'night';

  -- paused from the dashboard
  update app_config set flags = flags || '{"home_shopping": false}';
  begin perform get_shopping(g); assert false; exception when raise_exception then assert sqlerrm = 'feature_off'; end;
  assert (get_home_overview() -> 0 ->> 'count')::int = 0 and get_home_bills(g) is not null, 'bills still work';
  update app_config set flags = flags - 'home_shopping', rollouts = rollouts || '{"home_shopping": {"pct": 0, "users": []}, "home_bills": {"pct": 0, "users": []}}';
  delete from admin_settings where key in ('quiet_from', 'quiet_to', 'home_push_per_day', 'suggest_hour', 'shop_remind_hour', 'bill_hour');
end $$;

-- dashboard: keys + labels, admins only
do $$
declare adm uuid := gen_random_uuid(); u uuid := gen_random_uuid(); j jsonb;
begin
  insert into auth.users (id, email) values (adm, 'hm-adm@x.com'), (u, 'hm-u@x.com');
  update profiles set is_admin = true where id = adm;
  perform set_config('request.jwt.claim.sub', u::text, false);
  begin perform admin_setting_defs(); assert false; exception when insufficient_privilege or raise_exception then null; end;
  begin perform admin_setting_def_set('urgent_repeat_min', 60); assert false; exception when insufficient_privilege or raise_exception then null; end;
  perform set_config('request.jwt.claim.sub', adm::text, false);
  assert jsonb_array_length(admin_setting_defs()) = (select count(*) from setting_defs), 'all keys';
  perform admin_setting_def_set('urgent_repeat_min', 60); assert setting('urgent_repeat_min') = 60, 'changed';
  begin perform admin_setting_def_set('urgent_repeat_min', 1); assert false; exception when raise_exception then assert sqlerrm = 'bad_value'; end;
  begin perform admin_setting_def_set('nope', 1); assert false; exception when raise_exception then assert sqlerrm = 'bad_key'; end;
  perform admin_setting_def_set('urgent_repeat_min', null); assert setting('urgent_repeat_min') = 30, 'default back';
  assert (select labels -> 'home_shopping' ->> 'kind' = 'new' from app_config where platform = 'android'), 'ships as new';
  perform admin_update_config('{"labels": {"analysis": {"kind": "beta", "until": "2027-02-01"}, "home_shopping": null}}');
  assert (select labels -> 'analysis' ->> 'until' = '2027-02-01' and not labels ? 'home_shopping' and labels ? 'home_bills' from app_config where platform = 'ios'), 'merged, null removes';
  begin perform admin_update_config('{"labels": {"analysis": {"kind": "hot"}}}'); assert false; exception when raise_exception then assert sqlerrm = 'bad_value'; end;
end $$;

-- nothing is reachable around the functions
do $$ begin
  assert (select count(*) from information_schema.role_table_grants where grantee in ('anon', 'authenticated') and table_schema = 'public'
    and (table_name like 'shop\_%' or table_name like 'home\_%' or table_name = 'setting_defs')) = 0, 'no table grants';
  assert not has_function_privilege('authenticated', 'home_tick()', 'execute') and not has_function_privilege('authenticated', 'home_notify(uuid,uuid,text,text,text,text,text,text,text,jsonb,text,boolean)', 'execute')
    and not has_function_privilege('anon', 'get_shopping(uuid)', 'execute') and has_function_privilege('authenticated', 'shop_add(uuid,jsonb)', 'execute'), 'function grants';
end $$;
