-- Multi-payer expenses: payers must add up, balances use each payer's part, single-payer RPC still works.
\set ON_ERROR_STOP on
insert into auth.users (id, email, raw_user_meta_data) values
  ('00000000-0000-0000-0000-0000000000a1','mp1@x.com','{}'), ('00000000-0000-0000-0000-0000000000b1','mp2@x.com','{}');
do $$
declare
  a uuid := '00000000-0000-0000-0000-0000000000a1'; b uuid := '00000000-0000-0000-0000-0000000000b1';
  g uuid; ma uuid; mb uuid; mc uuid; e uuid; bal bigint;
begin
  perform set_config('request.jwt.claim.sub', a::text, false);
  g := public.create_group('G');
  ma := (select id from public.group_members where group_id = g and user_id = a);
  mb := public.add_ghost_member(g, 'B');
  mc := public.add_ghost_member(g, 'C');

  -- 300 total: A paid 200, B paid 100; split equally 100 each
  e := public.create_expense_multi(g, 'dinner', 30000,
    jsonb_build_array(jsonb_build_object('member_id', ma, 'paid_cents', 20000), jsonb_build_object('member_id', mb, 'paid_cents', 10000)),
    jsonb_build_array(jsonb_build_object('member_id', ma, 'share_cents', 10000), jsonb_build_object('member_id', mb, 'share_cents', 10000), jsonb_build_object('member_id', mc, 'share_cents', 10000)));
  select balance_cents into bal from public.get_group_balances(g) where member_id = ma; assert bal = 10000, 'A balance ' || bal;
  select balance_cents into bal from public.get_group_balances(g) where member_id = mb; assert bal = 0, 'B balance ' || bal;
  select balance_cents into bal from public.get_group_balances(g) where member_id = mc; assert bal = -10000, 'C balance ' || bal;
  assert (select paid_by from public.expenses where id = e) = ma, 'main payer is the largest';

  -- single payer RPC still records a payer row
  e := public.create_expense(g, 'taxi', 6000, mb, jsonb_build_array(jsonb_build_object('member_id', ma, 'share_cents', 3000), jsonb_build_object('member_id', mb, 'share_cents', 3000)));
  assert (select paid_cents from public.expense_payers where expense_id = e and member_id = mb) = 6000, 'default payer row';
  select balance_cents into bal from public.get_group_balances(g) where member_id = mb; assert bal = 3000, 'B after taxi ' || bal;
  assert (select sum(balance_cents) from public.get_group_balances(g)) = 0, 'balances sum to zero';
end $$;

do $$
declare a uuid := '00000000-0000-0000-0000-0000000000a1'; g uuid; ma uuid; ok boolean := false;
begin
  perform set_config('request.jwt.claim.sub', a::text, false);
  g := (select id from public.groups where name = 'G' limit 1);
  ma := (select id from public.group_members where group_id = g and user_id = a);
  begin
    perform public.create_expense_multi(g, 'bad', 5000, jsonb_build_array(jsonb_build_object('member_id', ma, 'paid_cents', 4000)),
      jsonb_build_array(jsonb_build_object('member_id', ma, 'share_cents', 5000)));
  exception when others then ok := sqlerrm = 'payers_mismatch'; end;
  assert ok, 'payers must add up to the amount';
end $$;
