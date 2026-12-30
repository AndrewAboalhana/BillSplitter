-- Group summary + member summary + expense items + my analysis (closed by default, own data, Pro parts stripped).
do $$
declare u uuid := gen_random_uuid(); stranger uuid := gen_random_uuid(); g uuid; mu uuid; mk uuid; ms uuid; mo uuid; e1 uuid; e2 uuid; e3 uuid; j jsonb;
  t date := (now() at time zone 'Africa/Cairo')::date; m0 date := date_trunc('month', (now() at time zone 'Africa/Cairo'))::date; c bigint;
  bill text := '{"currency":"EGP","merchant":"Nile Cafe","people":[{"name":"Ahmed","total":127.68,"service":12,"vat":15.68,"me":true},{"name":"Andrew","total":999}],"items":[{"name":"%s","price":%s,"qty":1,"by":[%s,0]},{"name":"Fries","price":%s,"qty":2,"by":[%s,0]}]}';
begin
  insert into auth.users (id, email) values (u, 'an-u@x.com'), (stranger, 'an-x@x.com');
  update profiles set display_name = 'Andrew A' where id = u;
  perform set_config('request.jwt.claim.sub', u::text, false);
  g := create_group('Sahel');
  select id into mu from group_members where group_id = g and user_id = u;
  mk := add_ghost_member(g, 'Karim'); ms := add_ghost_member(g, 'Sara'); mo := add_ghost_member(g, 'Omar');
  -- the numbers on the approved design
  e1 := create_expense_multi(g, 'إيجار الشاليه', 400000, jsonb_build_array(jsonb_build_object('member_id', mk, 'paid_cents', 200000), jsonb_build_object('member_id', ms, 'paid_cents', 200000)),
    (select jsonb_agg(jsonb_build_object('member_id', id, 'share_cents', 100000)) from group_members where group_id = g), t);
  e2 := create_expense_multi(g, 'بنزين', 80000, jsonb_build_array(jsonb_build_object('member_id', mk, 'paid_cents', 40000), jsonb_build_object('member_id', mu, 'paid_cents', 40000)),
    (select jsonb_agg(jsonb_build_object('member_id', id, 'share_cents', 20000)) from group_members where group_id = g), t);
  e3 := create_expense_multi(g, 'عشا السمك', 260000, jsonb_build_array(jsonb_build_object('member_id', mo, 'paid_cents', 100000), jsonb_build_object('member_id', mu, 'paid_cents', 160000)),
    jsonb_build_array(jsonb_build_object('member_id', mk, 'share_cents', 65000), jsonb_build_object('member_id', ms, 'share_cents', 60000),
      jsonb_build_object('member_id', mo, 'share_cents', 70000), jsonb_build_object('member_id', mu, 'share_cents', 65000)), t);
  perform record_settlement(g, mo, mk, 20000);

  j := jsonb_build_array(
    jsonb_build_object('member_id', mk, 'kind', 'item', 'name', 'جمبري', 'units', 1, 'unit_cents', 43000, 'amount_cents', 43000),
    jsonb_build_object('member_id', mk, 'kind', 'item', 'name', 'سلطة', 'units', 0.5, 'unit_cents', 15800, 'amount_cents', 7900),
    jsonb_build_object('member_id', mk, 'kind', 'service', 'amount_cents', 6100), jsonb_build_object('member_id', mk, 'kind', 'vat', 'amount_cents', 8000),
    jsonb_build_object('member_id', ms, 'kind', 'item', 'name', 'سمك', 'amount_cents', 60000),
    jsonb_build_object('member_id', mo, 'kind', 'item', 'name', 'سمك', 'amount_cents', 70000),
    jsonb_build_object('member_id', mu, 'kind', 'item', 'name', 'سمك', 'amount_cents', 50000), jsonb_build_object('member_id', mu, 'kind', 'vat', 'amount_cents', 15000));
  begin perform set_expense_items(e3, j - 0); assert false; exception when raise_exception then assert sqlerrm = 'items_mismatch', sqlerrm; end;
  begin perform set_expense_items(e3, j - 7 - 6); assert false; exception when raise_exception then assert sqlerrm = 'items_mismatch', 'every member needs rows'; end;
  perform set_expense_items(e3, j); perform set_expense_items(e3, j);
  assert (select count(*) from expense_items where expense_id = e3) = 8, 'replaced, not doubled';

  j := get_group_summary(g);
  assert (j ->> 'total_cents')::int = 740000 and jsonb_array_length(j -> 'members') = 4, 'total';
  assert (select x ->> 'paid_cents' = '240000' and x ->> 'share_cents' = '185000' and x ->> 'balance_cents' = '35000' from jsonb_array_elements(j -> 'members') x where x ->> 'name' = 'Karim'), 'karim';
  assert (select x ->> 'balance_cents' = '-70000' from jsonb_array_elements(j -> 'members') x where x ->> 'name' = 'Omar'), 'omar';
  assert (select sum((x ->> 'balance_cents')::int) = 0 and count(*) filter (where (x ->> 'me')::boolean) = 1 from jsonb_array_elements(j -> 'members') x), 'zero sum, one me';
  assert (get_group_summary(g, t + 1) ->> 'total_cents')::int = 0, 'period';
  j := get_member_summary(g, mk);
  assert jsonb_array_length(j -> 'paid') = 2 and jsonb_array_length(j -> 'share') = 3, 'member lists';
  assert (select jsonb_array_length(x -> 'items') = 4 from jsonb_array_elements(j -> 'share') x where x ->> 'title' = 'عشا السمك'), 'items of the dinner';
  assert j -> 'transfers' = '[{"name": "Omar", "cents": -20000}]', 'transfer ' || (j -> 'transfers');
  assert (j ->> 'paid_cents')::int - (j ->> 'share_cents')::int + (j -> 'transfers' -> 0 ->> 'cents')::int = (j ->> 'balance_cents')::int, 'adds up';

  -- keywords
  assert spend_category('Iced Latte') = 'coffee' and spend_category('لاتيه بالكراميل') = 'coffee' and spend_category('أوبر') = 'transport'
    and spend_category('سلطة') = 'food' and spend_category('Cheesecake') = 'dessert' and spend_category('مياه معدنية') = 'drinks'
    and spend_category('') = 'other' and spend_category('steak') = 'food' and spend_category('إيجار الشاليه') = 'home' and spend_category('فاتورة') = 'other', 'categories';

  -- analysis
  begin perform get_analysis(); assert false; exception when raise_exception then assert sqlerrm = 'feature_off', sqlerrm; end;
  update app_config set rollouts = jsonb_set(rollouts, '{analysis,users}', jsonb_build_array(u, stranger));
  insert into bill_history values
    (u, 1, (t - 100)::timestamp at time zone 'Africa/Cairo' + interval '12 hours', format(bill, 'Latte', 85, 85, 30, 15)::jsonb),
    (u, 2, t::timestamp at time zone 'Africa/Cairo' + interval '12 hours', format(bill, 'latte ', 110, 85 + 0, 30, 15)::jsonb),
    (u, 3, t::timestamp at time zone 'Africa/Cairo' + interval '12 hours', '{"currency":"USD","people":[{"name":"Andrew","total":50}]}'),
    (u, 4, t::timestamp at time zone 'Africa/Cairo' + interval '12 hours', '{"currency":"EGP","people":[{"name":"Karim","total":50}]}'),
    (u, 5, m0::timestamp at time zone 'Africa/Cairo' - interval '30 minutes', '{"currency":"","merchant":"Uber","people":[{"name":"andrew","total":40}]}');
  j := get_analysis('month');
  assert (j ->> 'mine_cents')::int = 185000 + 12768, 'mine: group shares + my bill, not USD / not mine / marked person wins: ' || (j ->> 'mine_cents');
  assert (j ->> 'bills')::int = 4 and jsonb_array_length(j -> 'list') = 4, 'bills';
  assert (j -> 'groups' ->> 'paid_cents')::int = 200000 and (j -> 'groups' ->> 'share_cents')::int = 185000, 'groups';
  assert (j ->> 'prev_cents')::int >= 4000 and (j -> 'prev_line' -> -1 ->> 'i')::int = (j ->> 'prev_days')::int, '23:30 Cairo on the last day stays in last month';
  assert (j ->> 'locked')::boolean and not j ? 'categories' and not j ? 'price' and not j ? 'tax', 'Free: values stripped';

  insert into entitlements values (u, 'pro_monthly', 'active', now() + interval '30 days', 'an', now());
  j := get_analysis('month');
  select sum((q ->> 'c')::bigint) into c from jsonb_array_elements(j -> 'categories') q;
  assert abs(c - (j ->> 'mine_cents')::int) <= 3, 'categories add up to my total: ' || c;
  assert (select (q ->> 'c')::int from jsonb_array_elements(j -> 'categories') q where q ->> 'k' = 'home') = 100000, 'home';
  assert (select (q ->> 'c')::int from jsonb_array_elements(j -> 'categories') q where q ->> 'k' = 'coffee') = 10853, 'latte carries its part of service and VAT';
  assert (j -> 'tax' ->> 'service_cents')::int = 1200 and (j -> 'tax' ->> 'vat_cents')::int = 1568 + 15000 and (j -> 'tax' ->> 'base_cents')::int = 12768 + 65000, 'tax';
  assert (j -> 'price' ->> 'old_cents')::int = 8500 and (j -> 'price' ->> 'new_cents')::int = 11000 and j -> 'price' ->> 'place' = 'Nile Cafe'
    and (j -> 'price' ->> 'extra_cents')::int = round(2500 * 0.773) and (j -> 'price' ->> 'times')::int = 1, 'price ' || (j -> 'price');
  -- two sizes on one receipt are not a price rise
  update bill_history set payload = jsonb_set(payload, '{items}', (payload -> 'items') || '[{"name":"Latte","price":85,"by":[85,0]}]') where user_id = u and local_id = 2;
  assert get_analysis('month') ->> 'price' is null, 'sizes';
  perform get_analysis('quarter'); perform get_analysis('year');
  begin perform get_analysis('week'); assert false; exception when raise_exception then assert sqlerrm = 'bad_period', sqlerrm; end;

  -- an outsider
  perform set_config('request.jwt.claim.sub', stranger::text, false);
  assert (get_analysis() ->> 'bills')::int = 0, 'own data only';
  begin perform get_group_summary(g); assert false; exception when raise_exception then assert sqlerrm = 'forbidden', sqlerrm; end;
  begin perform get_member_summary(g, mk); assert false; exception when raise_exception then assert sqlerrm = 'forbidden', sqlerrm; end;
  begin perform set_expense_items(e3, '[]'); assert false; exception when raise_exception then assert sqlerrm = 'forbidden', sqlerrm; end;
  assert not has_function_privilege('authenticated', 'analysis_bills(uuid, date, date)', 'execute') and not has_function_privilege('authenticated', 'analysis_items(uuid, date, date)', 'execute'), 'helpers private';
  assert not has_table_privilege('authenticated', 'expense_items', 'insert') and not has_function_privilege('anon', 'get_analysis(text)', 'execute'), 'grants';
  update app_config set rollouts = jsonb_set(rollouts, '{analysis,users}', '[]');
  perform set_config('request.jwt.claim.sub', '', false);
end $$;
