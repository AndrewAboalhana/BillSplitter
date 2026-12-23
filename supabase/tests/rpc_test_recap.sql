-- Recap: closed by default, counts from groups + history, Pro parts stripped for Free, tester sees cards any day.
do $$
declare u uuid := gen_random_uuid(); x uuid := gen_random_uuid(); g uuid; mu uuid; mk uuid; ms uuid; e uuid; j jsonb; y int := 2025; i int;
begin
  insert into auth.users (id, email) values (u, 'rcp-u@x.com'), (x, 'rcp-x@x.com');
  update profiles set display_name = 'Andrew A', platform = 'android' where id = u;
  assert not feature_on('recap_year', u) and not feature_on('recap_month', u), 'ships closed';
  perform set_config('request.jwt.claim.sub', u::text, false);
  assert recap_cards() = '[]'::jsonb, 'no cards while closed';
  begin perform get_recap(y); assert false, 'closed'; exception when raise_exception then assert sqlerrm = 'feature_off', sqlerrm; end;
  update app_config set rollouts = jsonb_set(jsonb_set(rollouts, '{recap_year,users}', jsonb_build_array(u::text)), '{recap_month,users}', jsonb_build_array(u::text));
  assert feature_on('recap_year', u) and feature_on('recap_month', u), 'tester on';

  g := create_group('Recap');
  select id into mu from group_members where group_id = g and user_id = u;
  insert into group_members (group_id, ghost_name) values (g, 'Karim') returning id into mk;
  insert into group_members (group_id, ghost_name) values (g, 'Sara') returning id into ms;
  for i in 1..6 loop
    insert into expenses (group_id, title, amount_cents, paid_by, created_by, expense_date)
      values (g, case when i <= 3 then 'Rokna' else 'Dinner' end, 3000, case when i <= 4 then mu else mk end, u, make_date(y, i, 5)) returning id into e;
    insert into expense_splits values (e, mu, 1000), (e, mk, 1000);
    if i >= 4 then insert into expense_splits values (e, ms, 1000); end if;
  end loop;
  -- one I'm not part of
  insert into expenses (group_id, title, amount_cents, paid_by, created_by, expense_date) values (g, 'Theirs', 500, mk, u, make_date(y, 6, 5)) returning id into e;
  insert into expense_splits values (e, mk, 500);
  -- 23:30 UTC on 31 May is already June in Cairo
  insert into bill_history values (u, 1, make_timestamptz(y, 5, 31, 23, 30, 0, 'UTC'),
    '{"id":1,"createdAtMs":0,"currency":"EGP","total":50,"itemCount":2,"merchant":"rokna","includesMe":true,"people":[{"name":"Andrew","total":20.5},{"name":"KARIM","total":29.5}]}');

  j := get_recap(y);
  assert (j ->> 'bills')::int = 7, 'bills ' || (j ->> 'bills');
  assert (j ->> 'people')::int = 2, 'people merged by name, me excluded: ' || (j ->> 'people');
  assert j -> 'partner' ->> 'count' = '7', 'partner';
  assert j -> 'place' ->> 'count' = '4', 'place counts matching group titles';
  assert (j ->> 'first_payer')::int = 4 and (j ->> 'group_bills')::int = 6, 'first payer';
  assert not (j ? 'mine_cents') and not (j ? 'day_list') and not (j ? 'months'), 'Pro parts stripped';

  insert into entitlements values (u, 'pro_monthly', 'active', now() + interval '30 days', 'h', now());
  j := get_recap(y);
  assert (j ->> 'mine_cents')::bigint = 6 * 1000 + 2050, 'mine ' || (j ->> 'mine_cents');
  assert jsonb_array_length(j -> 'months') = 12 and j -> 'months' -> 5 ->> 'n' = '2', 'Cairo month';
  assert jsonb_array_length(j -> 'top_people') = 2, 'top people';
  assert j -> 'newcomer' ->> 'name' = 'Sara' and j -> 'newcomer' ->> 'month' = '4', 'newcomer';
  assert (j ->> 'streak')::int >= 1, 'streak';
  j := get_recap(y, 6);
  assert (j ->> 'bills')::int = 2 and (j ->> 'prev_bills')::int = 1, 'month';

  -- the two switches are independent, for the RPC and for the Home cards
  for i in 1..5 loop
    insert into bill_history values (u, 100 + i, now(), '{"currency":"EGP","merchant":"","people":[{"name":"Andrew","total":1},{"name":"Karim","total":1}]}');
  end loop;
  assert jsonb_array_length(recap_cards()) = 2, 'tester: both cards';
  update app_config set flags = flags || '{"recap_month": false}';
  assert (get_recap(y) ->> 'bills')::int = 7, 'year still open';
  begin perform get_recap(y, 6); assert false, 'month closed'; exception when raise_exception then assert sqlerrm = 'feature_off', sqlerrm; end;
  assert jsonb_array_length(recap_cards()) = 1 and recap_cards() -> 0 ->> 'month' is null, 'only the year card';
  update app_config set flags = flags || '{"recap_month": true, "recap_year": false}';
  assert (get_recap(y, 6) ->> 'bills')::int = 2, 'month open';
  begin perform get_recap(y); assert false, 'year closed'; exception when raise_exception then assert sqlerrm = 'feature_off', sqlerrm; end;
  assert jsonb_array_length(recap_cards()) = 1 and recap_cards() -> 0 ->> 'month' is not null, 'only the month card';
  update app_config set flags = flags - 'recap_year' - 'recap_month';

  -- somebody else sees nothing of mine
  update app_config set rollouts = jsonb_set(rollouts, '{recap_year,users}', jsonb_build_array(x::text));
  perform set_config('request.jwt.claim.sub', x::text, false);
  assert (get_recap(y) ->> 'bills')::int = 0, 'own data only';
  assert not has_function_privilege('authenticated', 'recap_bills(uuid, date, date)', 'execute'), 'helper is private';
  assert not has_function_privilege('anon', 'get_recap(int, int)', 'execute'), 'anon';
  update app_config set rollouts = jsonb_set(jsonb_set(rollouts, '{recap_year,users}', '[]'), '{recap_month,users}', '[]');
  perform set_config('request.jwt.claim.sub', '', false);
end $$;
