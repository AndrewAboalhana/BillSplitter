-- «قسمتك» (Your Split): yearly + monthly recap, computed on demand from rows that already exist
-- (group expenses + the account's mirrored bill history). Nothing new is stored.
-- Private by design: only the caller's own recap, and Pro-only parts are stripped on the server for Free.
-- Created by Andrew Abo Alhana — AA

-- Two switches: recap_year and recap_month. Both ship closed (rollout 0 %); testers go in the allow-list, opening = raise
-- pct on the dashboard. A single early "recap" switch, where it exists, hands its settings to both and goes away.
update public.app_config set
  rollouts = jsonb_build_object(
      'recap_year', coalesce(rollouts -> 'recap', '{"pct": 0, "users": []}'::jsonb),
      'recap_month', coalesce(rollouts -> 'recap', '{"pct": 0, "users": []}'::jsonb)) || (rollouts - 'recap'),
  flags = case when flags ? 'recap' then jsonb_build_object('recap_year', flags -> 'recap', 'recap_month', flags -> 'recap') else '{}'::jsonb end || (flags - 'recap');

-- Every bill the user took part in, in Cairo days. Not callable by clients.
create or replace function public.recap_bills(p_uid uuid, p_from date, p_to date)
returns table (src text, bill_id text, day date, title text, mine_cents bigint, paid_first boolean, people text[])
language sql stable security definer set search_path = public as $$
  with me as (
    select array['أنا', 'انا', 'me'] || array_remove(array[
      lower(trim(p.display_name)), lower(split_part(trim(p.display_name), ' ', 1))], '') as names
    from profiles p where p.id = p_uid)
  select 'group', e.id::text, e.expense_date, trim(e.title),
    -- Sums are EGP only; other currencies still count as bills.
    case when upper(g.currency) in ('EGP', 'ج.م') then coalesce(s.share_cents, 0) else 0 end,
    coalesce((select ep.member_id = m.id from expense_payers ep where ep.expense_id = e.id
              order by ep.paid_cents desc, ep.member_id limit 1), e.paid_by = m.id),
    coalesce((select array_agg(distinct trim(coalesce(op.display_name, om.ghost_name)))
      from expense_splits os join group_members om on om.id = os.member_id left join profiles op on op.id = om.user_id
      where os.expense_id = e.id and om.id <> m.id and os.share_cents > 0
        and coalesce(op.display_name, om.ghost_name) is not null), '{}')
  from group_members m
    join groups g on g.id = m.group_id
    join expenses e on e.group_id = m.group_id
    left join expense_splits s on s.expense_id = e.id and s.member_id = m.id
  where m.user_id = p_uid and e.expense_date between p_from and p_to
    and (coalesce(s.share_cents, 0) > 0 or e.paid_by = m.id)
  union all
  select 'solo', h.local_id::text, (h.created_at at time zone 'Africa/Cairo')::date, trim(coalesce(h.payload ->> 'merchant', '')),
    case when upper(coalesce(h.payload ->> 'currency', '')) in ('', 'EGP', 'ج.م') then coalesce((
      select round(sum((x ->> 'total')::numeric) * 100)::bigint from jsonb_array_elements(h.payload -> 'people') x
      where lower(trim(x ->> 'name')) = any (me.names)), 0) else 0 end,
    false,
    coalesce((select array_agg(distinct trim(x ->> 'name')) from jsonb_array_elements(h.payload -> 'people') x
      where trim(coalesce(x ->> 'name', '')) <> '' and not lower(trim(x ->> 'name')) = any (me.names)), '{}')
  from bill_history h cross join me
  where h.user_id = p_uid and jsonb_typeof(h.payload -> 'people') = 'array'
    and (h.created_at at time zone 'Africa/Cairo')::date between p_from and p_to
$$;
revoke all on function public.recap_bills(uuid, date, date) from public, anon, authenticated;

create or replace function public.get_recap(p_year int, p_month int default null) returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare
  me uuid := auth.uid(); pro boolean; d0 date; d1 date; r jsonb; monthly boolean := p_month is not null;
  n_bills int; n_group int; n_first int; n_settle int; n_people int; n_days int; max_table int;
  partner record; place record; best record; persona text; streak int; total bigint;
begin
  if me is null then raise exception 'not_authenticated'; end if;
  if not feature_on(case when monthly then 'recap_month' else 'recap_year' end, me) then raise exception 'feature_off'; end if;
  if p_year not between 2000 and 2100 or coalesce(p_month, 1) not between 1 and 12 then raise exception 'bad_period'; end if;
  pro := is_pro(me);
  d0 := make_date(p_year, coalesce(p_month, 1), 1);
  d1 := (d0 + case when monthly then interval '1 month' else interval '1 year' end - interval '1 day')::date;

  select count(*), count(*) filter (where src = 'group'), count(*) filter (where paid_first), count(distinct day),
         coalesce(max(cardinality(people) + 1), 0), coalesce(sum(mine_cents), 0)
    into n_bills, n_group, n_first, n_days, max_table, total from recap_bills(me, d0, d1);
  select count(distinct lower(x)) into n_people from recap_bills(me, d0, d1) b, unnest(b.people) x;
  select min(x) as name, count(*)::int as n into partner from recap_bills(me, d0, d1) b, unnest(b.people) x
    group by lower(x) order by count(*) desc, max(b.day) desc, lower(x) limit 1;
  -- A place is a shop name read from a receipt; group expenses with the same title count as visits too.
  select min(b.title) as name, count(*)::int as n into place from recap_bills(me, d0, d1) b
    where b.title <> '' and lower(b.title) in (
      select lower(trim(h.payload ->> 'merchant')) from bill_history h where h.user_id = me)
    group by lower(b.title) order by count(*) desc, max(b.day) desc, lower(b.title) limit 1;
  select b.day, count(*)::int as n,
      (select t.title from recap_bills(me, d0, d1) t where t.day = b.day and t.title <> '' order by t.src desc, t.bill_id limit 1) as title
    into best from recap_bills(me, d0, d1) b group by b.day order by count(*) desc, b.day desc limit 1;
  select count(*) into n_settle from settlements s join group_members m on m.id = s.from_member
    where m.user_id = me and (s.created_at at time zone 'Africa/Cairo')::date between d0 and d1;
  -- Longest run of consecutive weeks with at least one bill.
  select coalesce(max(c), 0) into streak from (
    select count(*) as c from (
      select w, w - (row_number() over (order by w))::int * 7 as grp
      from (select distinct date_trunc('week', day)::date as w from recap_bills(me, d0, d1)) q) z group by grp) y;

  persona := case
    when monthly and n_settle >= 2 then 'settler'
    when n_first >= (case when monthly then 3 else 5 end) and n_first * 2 >= n_group then 'bank'
    when n_settle >= 8 then 'settler'
    when max_table >= 7 then 'host'
    when coalesce(best.n, 0) >= 3 then 'night'
    when coalesce(place.n, 0) >= 3 and place.n * 10 >= n_bills * 3 then 'regular'
    when coalesce(partner.n, 0) >= 3 and partner.n * 10 >= n_bills * 6 then 'duo'
    else 'fair' end;

  r := jsonb_build_object(
    'year', p_year, 'month', p_month, 'pro', pro, 'bills', n_bills,
    'min_bills', case when monthly then 3 else 5 end,
    'name', (select split_part(trim(display_name), ' ', 1) from profiles where id = me),
    'username', (select username from profiles where id = me),
    'people', n_people, 'group_bills', n_group, 'first_payer', n_first, 'settled', n_settle, 'table', max_table,
    'days', n_days, 'persona', persona,
    'partner', case when partner.name is null then null else jsonb_build_object('name', partner.name, 'count', partner.n) end,
    'place', case when place.name is null then null else jsonb_build_object('name', place.name, 'count', place.n) end);
  -- Free gets the calendar on a month; the year day by day is Pro.
  if monthly or pro then
    r := r || jsonb_build_object('day_list', coalesce((select jsonb_agg(jsonb_build_object('d', q.day, 'n', q.n) order by q.day)
      from (select day, count(*)::int as n from recap_bills(me, d0, d1) group by day) q), '[]'::jsonb));
  end if;
  if not pro then return r; end if;

  return r || jsonb_build_object(
    'streak', streak, 'mine_cents', total,
    'best_day', case when best.day is null then null else jsonb_build_object('d', best.day, 'n', best.n, 'title', coalesce(best.title, '')) end,
    'prev_bills', case when monthly then (select count(*) from recap_bills(me, (d0 - interval '1 month')::date, d0 - 1)) end,
    'months', (select jsonb_agg(jsonb_build_object('n', coalesce(q.n, 0), 'cents', coalesce(q.c, 0)) order by m)
      from generate_series(1, 12) m left join (
        select extract(month from day)::int as mm, count(*)::int as n, sum(mine_cents)::bigint as c
        from recap_bills(me, make_date(p_year, 1, 1), make_date(p_year, 12, 31)) group by 1) q on q.mm = m),
    'top_people', coalesce((select jsonb_agg(jsonb_build_object('name', q.name, 'count', q.n) order by q.n desc, q.name)
      from (select min(x) as name, count(*)::int as n from recap_bills(me, d0, d1) b, unnest(b.people) x
            group by lower(x) order by count(*) desc, min(x) limit 6) q), '[]'::jsonb),
    -- Someone who joined after January and has not missed a month since.
    'newcomer', (select jsonb_build_object('name', q.name, 'month', q.first_m) from (
        select min(x) as name, min(extract(month from b.day))::int as first_m, count(distinct extract(month from b.day))::int as got, count(*) as n
        from recap_bills(me, d0, d1) b, unnest(b.people) x group by lower(x)) q
      where not monthly and q.first_m > 1 and q.got >= 3
        and q.got >= (select max(extract(month from day))::int from recap_bills(me, d0, d1)) - q.first_m + 1
      order by q.n desc, q.name limit 1));
end $$;
revoke all on function public.get_recap(int, int) from public, anon;
grant execute on function public.get_recap(int, int) to authenticated;

-- What Home should show now. Year: 20 Dec – 31 Jan. Month: days 1–10, for the month that just ended.
-- Each has its own switch. Accounts in a switch's allow-list (testers) see that card any day.
create or replace function public.recap_cards() returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare me uuid := auth.uid(); t date := (now() at time zone 'Africa/Cairo')::date; y_on boolean; m_on boolean; y_test boolean; m_test boolean; y int; m0 date; n int; out jsonb := '[]'::jsonb;
begin
  if me is null then raise exception 'not_authenticated'; end if;
  y_on := feature_on('recap_year', me); m_on := feature_on('recap_month', me);
  y_test := exists (select 1 from app_config where rollouts -> 'recap_year' -> 'users' ? me::text);
  m_test := exists (select 1 from app_config where rollouts -> 'recap_month' -> 'users' ? me::text);
  y := case when not y_on then null when extract(month from t) = 1 and not y_test then extract(year from t)::int - 1
            when y_test or (extract(month from t) = 12 and extract(day from t) >= 20) then extract(year from t)::int end;
  if y is not null then
    select count(*) into n from recap_bills(me, make_date(y, 1, 1), make_date(y, 12, 31));
    -- "2 more to go" only makes sense while the year is still open.
    if n >= 5 or (n >= 1 and y = extract(year from t)) then
      out := out || jsonb_build_object('year', y, 'month', null, 'bills', n, 'need', greatest(5 - n, 0), 'pro', is_pro(me));
    end if;
  end if;
  m0 := case when not m_on then null when m_test then date_trunc('month', t)::date when extract(day from t) <= 10 then (date_trunc('month', t) - interval '1 month')::date end;
  if m0 is not null then
    select count(*) into n from recap_bills(me, m0, (m0 + interval '1 month' - interval '1 day')::date);
    if n >= 3 then
      out := out || jsonb_build_object('year', extract(year from m0)::int, 'month', extract(month from m0)::int, 'bills', n, 'need', 0, 'pro', is_pro(me));
    end if;
  end if;
  return out;
end $$;
revoke all on function public.recap_cards() from public, anon;
grant execute on function public.recap_cards() to authenticated;
