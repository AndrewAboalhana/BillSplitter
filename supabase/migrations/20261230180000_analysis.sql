-- «ملخص الجروب» (who paid what, for what) and «تحليلك» (a person's own spending analysis).
-- Group summary shows only what group members can already read; the analysis is the caller's own data and its Pro
-- parts are stripped here for Free. Plain sums, no AI.
-- Created by Andrew Abo Alhana — AA

-- Both ship closed (rollout 0 %): testers go in the allow-list, opening = raise pct on the dashboard.
update public.app_config set rollouts = '{"analysis": {"pct": 0, "users": []}, "group_summary": {"pct": 0, "users": []}}'::jsonb || rollouts;

-- Saved bills now carry their items, so the size cap grows from 8 KB.
create or replace function public.save_bill_history(p_local_id bigint, p_created_ms bigint, p_payload jsonb)
returns void language plpgsql security definer set search_path = public as $$
declare v_user uuid := auth.uid();
begin
  if v_user is null then raise exception 'not_signed_in'; end if;
  if pg_column_size(p_payload) > 32000 then raise exception 'too_large'; end if;
  insert into bill_history (user_id, local_id, created_at, payload) values (v_user, p_local_id, to_timestamp(p_created_ms / 1000.0), p_payload)
  on conflict (user_id, local_id) do update set created_at = excluded.created_at, payload = excluded.payload;
  delete from bill_history where user_id = v_user and local_id in (
    select local_id from bill_history where user_id = v_user order by created_at desc offset 300
  );
end $$;

-- What each member's share of a by-items expense is made of. Per member the rows add up to expense_splits.share_cents.
create table public.expense_items (
  id           bigint generated always as identity primary key,
  expense_id   uuid not null references public.expenses (id) on delete cascade,
  member_id    uuid not null references public.group_members (id) on delete cascade,
  kind         text not null check (kind in ('item', 'service', 'vat', 'other')),  -- other = discount, delivery, tip, deposit
  name         text not null default '' check (char_length(name) <= 80),
  units        numeric(9, 3) not null default 1,   -- 0.5 = half of one unit
  unit_cents   bigint not null default 0,
  amount_cents bigint not null
);
create index expense_items_expense_idx on public.expense_items (expense_id, member_id);
create index expense_items_member_idx on public.expense_items (member_id);
alter table public.expense_items enable row level security;
create policy expense_items_read on public.expense_items for select to authenticated
  using (exists (select 1 from public.expenses e where e.id = expense_id and public.is_group_member(e.group_id)));
revoke all on public.expense_items from anon, authenticated;
grant select on public.expense_items to authenticated;

-- Called right after create_expense by whoever added it. Calling again replaces the rows.
create function public.set_expense_items(p_expense uuid, p_items jsonb) returns void
language plpgsql security definer set search_path = public as $$
declare e expenses;
begin
  select * into e from expenses where id = p_expense;
  if not found or e.created_by is distinct from auth.uid() or not is_group_member(e.group_id) then raise exception 'forbidden'; end if;
  if jsonb_typeof(p_items) is distinct from 'array' or jsonb_array_length(p_items) not between 1 and 2000 then raise exception 'invalid_items'; end if;
  if exists (
    select 1 from (select member_id, share_cents from expense_splits where expense_id = p_expense) s
      full join (select (x ->> 'member_id')::uuid as member_id, sum((x ->> 'amount_cents')::bigint) as c from jsonb_array_elements(p_items) x group by 1) i using (member_id)
    where s.share_cents is distinct from i.c) then raise exception 'items_mismatch'; end if;
  delete from expense_items where expense_id = p_expense;
  insert into expense_items (expense_id, member_id, kind, name, units, unit_cents, amount_cents)
  select p_expense, (x ->> 'member_id')::uuid, x ->> 'kind', left(trim(coalesce(x ->> 'name', '')), 80),
    coalesce((x ->> 'units')::numeric, 1), coalesce((x ->> 'unit_cents')::bigint, 0), (x ->> 'amount_cents')::bigint
  from jsonb_array_elements(p_items) x;
end $$;

-- ------------------------------------------------------------ group summary
-- p_from limits paid / share to expenses since that day; transfers and balances are always the whole story.
create function public.get_group_summary(p_group uuid, p_from date default null) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  if not is_group_member(p_group) then raise exception 'forbidden'; end if;
  return (
    with ex as (select id, amount_cents from expenses where group_id = p_group and (p_from is null or expense_date >= p_from)),
    m as (
      select b.member_id, b.display_name, b.user_id, b.balance_cents, b.ord, gm.removed_at,
        coalesce((select sum(x.paid_cents) from expense_payers x join ex on ex.id = x.expense_id where x.member_id = b.member_id), 0) as paid,
        coalesce((select sum(x.share_cents) from expense_splits x join ex on ex.id = x.expense_id where x.member_id = b.member_id), 0) as share
      from get_group_balances(p_group) with ordinality b(member_id, display_name, is_ghost, user_id, balance_cents, instapay_address, ord)
        join group_members gm on gm.id = b.member_id),
    pics as (select (u ->> 'user_id')::uuid as user_id, (u ->> 'avatar_ver')::int as ver from jsonb_array_elements(group_member_usernames(p_group)) u)
    select jsonb_build_object(
      'name', g.name, 'currency', g.currency,
      'total_cents', (select coalesce(sum(amount_cents), 0) from ex), 'count', (select count(*) from ex),
      'members', coalesce((select jsonb_agg(jsonb_build_object('id', m.member_id, 'name', m.display_name, 'me', m.user_id is not distinct from auth.uid(),
          'user_id', m.user_id, 'avatar_ver', coalesce(pics.ver, 0), 'paid_cents', m.paid, 'share_cents', m.share, 'balance_cents', m.balance_cents) order by m.ord)
        from m left join pics on pics.user_id = m.user_id
        where m.removed_at is null or m.paid > 0 or m.share > 0 or m.balance_cents <> 0), '[]'))
    from groups g where g.id = p_group);
end $$;

create function public.get_member_summary(p_group uuid, p_member uuid, p_from date default null) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  if not is_group_member(p_group) then raise exception 'forbidden'; end if;
  if not exists (select 1 from group_members where id = p_member and group_id = p_group) then raise exception 'invalid_member'; end if;
  return (
    with ex as (select * from expenses where group_id = p_group and (p_from is null or expense_date >= p_from))
    select jsonb_build_object(
      'paid_cents', coalesce((select sum(x.paid_cents) from expense_payers x join ex on ex.id = x.expense_id where x.member_id = p_member), 0),
      'share_cents', coalesce((select sum(x.share_cents) from expense_splits x join ex on ex.id = x.expense_id where x.member_id = p_member), 0),
      'balance_cents', (select balance_cents from get_group_balances(p_group) b where b.member_id = p_member),
      'paid', coalesce((select jsonb_agg(to_jsonb(q) order by q.date desc, q.created_at desc) from (
          select ex.id, ex.title, ex.expense_date as date, ex.created_at, x.paid_cents as cents, ex.amount_cents as total_cents, spend_category(ex.title) as k
          from expense_payers x join ex on ex.id = x.expense_id where x.member_id = p_member
          order by ex.expense_date desc, ex.created_at desc limit 200) q), '[]'),
      'share', coalesce((select jsonb_agg(to_jsonb(q) order by q.date desc, q.created_at desc) from (
          select ex.id, ex.title, ex.expense_date as date, ex.created_at, x.share_cents as cents, spend_category(ex.title) as k,
            (select count(*) from expense_splits o where o.expense_id = ex.id and o.share_cents > 0) as people,
            coalesce((select jsonb_agg(jsonb_build_object('kind', i.kind, 'name', i.name, 'units', i.units, 'cents', i.amount_cents) order by i.id)
              from expense_items i where i.expense_id = ex.id and i.member_id = p_member and i.amount_cents <> 0), '[]') as items
          from expense_splits x join ex on ex.id = x.expense_id where x.member_id = p_member and x.share_cents > 0
          order by ex.expense_date desc, ex.created_at desc limit 200) q), '[]'),
      -- + = this member sent money, - = received it
      'transfers', coalesce((select jsonb_agg(jsonb_build_object('name', q.name, 'cents', q.cents) order by abs(q.cents) desc) from (
          select coalesce(p.display_name, o.ghost_name, 'Member') as name, sum(t.cents) as cents from (
            select to_member as other, amount_cents as cents from settlements where group_id = p_group and from_member = p_member
            union all select from_member, -amount_cents from settlements where group_id = p_group and to_member = p_member) t
            join group_members o on o.id = t.other left join profiles p on p.id = o.user_id
          group by t.other, sign(t.cents), p.display_name, o.ghost_name) q), '[]')));
end $$;

-- ------------------------------------------------------------ my analysis
-- One spelling for matching: lower case, no diacritics, one alef / yeh / teh form, single spaces.
create function public.text_key(p text) returns text language sql immutable set search_path = public as $$
  select trim(regexp_replace(translate(regexp_replace(lower(coalesce(p, '')), '[ًٌٍَُِّْـ]', '', 'g'), 'أإآىة', 'ااايه'), '\s+', ' ', 'g'))
$$;

-- Keyword category of an item, expense title or shop name. First match wins; short words are matched whole.
create function public.spend_category(p text) returns text language sql immutable set search_path = public as $$
  select case
    when k = '  ' then 'other'
    when k ~ '(اوبر|كريم رايد|uber|careem|indrive|didi|taxi|تاكسي|بنزين|سولار|fuel|petrol|gasoline|مواصل|توصيله|transport|parking|باركينج|ركنه السياره|كارته|toll |metro|مترو|قطر |قطار|train|flight|طيران|اتوبيس| bus )' then 'transport'
    when k ~ '(cheesecake|تشيز كيك|cake|كيك|كيكه|dessert|حلو|حلويات|ice ?cream|ايس كريم|جيلاتي|gelato|waffle|وافل|pancake|بان كيك|crepe nutella|brownie|براوني|cookie|كوكيز|donut|دونات|دوناتس|كنافه|بسبوسه|بقلاوه|ام علي|ارز بلبن|رز بلبن|tiramisu|تيراميسو|molten|مولتن|sundae|croissant chocolate)' then 'dessert'
    when k ~ '(latte|لاتيه|coffee|كوفي|قهوه|cappu|كابتشينو|كابوتشينو|espresso|اسبريسو|macchiato|ماكياتو|mocha|موكا|americano|امريكانو|nescafe|نسكافيه|flat white|فلات وايت|cortado|كورتادو|cold brew|frapp|فرابي|كافيه|cafe|café)' then 'coffee'
    when k ~ '( tea |شاي|juice|عصير|water|مياه| ميه | مايه |cola|كولا|pepsi|بيبسي|sprite|سبرايت|7up|fanta|فانتا|soda|صودا|smoothie|سموذي|milkshake|ميلك شيك|mojito|موهيتو|lemonade|ليمون|redbull|red bull|ريد بول|drink|مشروب|كركديه|سحلب)' then 'drinks'
    when k ~ '(ايجار|rent |شاليه|chalet|hotel|فندق|airbnb|اوتيل|كهربا|electric|غاز|انترنت|internet|wifi|واي فاي|فاتوره الميه|صيانه|maintenance|بواب|نظافه|cleaning)' then 'home'
    when k ~ '(سوبر ماركت|سوبرماركت|supermarket|grocer|بقاله|carrefour|كارفور|kazyon|كازيون|hyper|هايبر|seoudi|سعودي ماركت|gourmet|بيم |خضار|طلبات البيت|market)' then 'groceries'
    when k ~ '(cinema|سينما|ticket|تذاكر|تذكره|حفله|concert|party|bowling|بولينج|padel|بادل|ملعب|playstation|بلايستيشن|شيشه|shisha|رحله بحريه|safari|سفاري|gift|هديه)' then 'fun'
    when k ~ '(burger|برجر|pizza|بيتزا|pasta|مكرونه|باستا|chicken|فراخ|دجاج|تشيكن|meat|لحم|لحمه|beef|بيف|steak|ستيك|kebab|كباب|kofta|كفته|shawer|shawar|شاورما|fish|سمك|shrimp|جمبري|seafood|sushi|سوشي|salad|سلطه|soup|شوربه|rice|ارز| رز |fries|بطاطس|sandwich|ساندوتش|سندوتش|wrap|crepe|كريب|foul|فول|falafel|طعميه|koshar|كشري|bread|عيش|cheese|جبنه|egg|بيض|nachos|ناتشوز|wings|dip|appetizer|tawook|طاووق|hawawshi|حواوشي|mashwy|مشوي|مشويات|dinner|عشا|غدا|lunch|breakfast|فطار|سحور|اكل|food|meal|وجبه|restaurant|مطعم|kfc|mcdonald|ماكدونالدز|talabat|طلبات|elmenus|combo|كومبو|taco|noodle|نودلز|ريزو|rizo|منسف|محشي|ملوخيه|حمام|bbq|grill|جريل)' then 'food'
    else 'other' end
  from (select ' ' || text_key(p) || ' ' as k) q
$$;

-- Every EGP bill / group expense I have a share in, with what is known about it. Private helper.
create function public.analysis_bills(p_uid uuid, p_from date, p_to date)
returns table (src text, bill_id text, day date, title text, place text, mine_cents bigint, paid_cents bigint, service_cents bigint, vat_cents bigint)
language sql stable security definer set search_path = public as $$
  with names as (
    select array['أنا', 'انا', 'me'] || array_remove(array[
      lower(trim(p.display_name)), lower(split_part(trim(p.display_name), ' ', 1))], '') as list
    from profiles p where p.id = p_uid),
  shops as (select distinct text_key(payload ->> 'merchant') as k from bill_history where user_id = p_uid)
  select 'group', e.id::text, e.expense_date, trim(e.title),
    -- A group title is a place only when it is a shop I have a receipt from ("Dinner" is not a place).
    case when text_key(e.title) in (select k from shops where k <> '') then text_key(e.title) else '' end,
    coalesce(s.share_cents, 0),
    coalesce((select sum(ep.paid_cents) from expense_payers ep where ep.expense_id = e.id and ep.member_id = m.id), 0)::bigint,
    coalesce((select sum(i.amount_cents) from expense_items i where i.expense_id = e.id and i.member_id = m.id and i.kind = 'service'), 0)::bigint,
    coalesce((select sum(i.amount_cents) from expense_items i where i.expense_id = e.id and i.member_id = m.id and i.kind = 'vat'), 0)::bigint
  from group_members m
    join groups g on g.id = m.group_id
    join expenses e on e.group_id = m.group_id
    left join expense_splits s on s.expense_id = e.id and s.member_id = m.id
  where m.user_id = p_uid and upper(g.currency) in ('EGP', 'ج.م') and e.expense_date between p_from and p_to
    and (coalesce(s.share_cents, 0) > 0 or exists (select 1 from expense_payers ep where ep.expense_id = e.id and ep.member_id = m.id))
  union all
  select 'solo', h.local_id::text, (h.created_at at time zone 'Africa/Cairo')::date, trim(coalesce(h.payload ->> 'merchant', '')),
    text_key(h.payload ->> 'merchant'),
    round((me.p ->> 'total')::numeric * 100)::bigint, 0,
    round(coalesce((me.p ->> 'service')::numeric, 0) * 100)::bigint, round(coalesce((me.p ->> 'vat')::numeric, 0) * 100)::bigint
  from bill_history h cross join names
    -- "ده أنا" wins; bills without it fall back to my name.
    cross join lateral (
      select x as p from jsonb_array_elements(case when jsonb_typeof(h.payload -> 'people') = 'array' then h.payload -> 'people' else '[]' end) x
      where coalesce((x ->> 'me')::boolean, false) or lower(trim(x ->> 'name')) = any (names.list)
      order by coalesce((x ->> 'me')::boolean, false) desc limit 1) me
  where h.user_id = p_uid and upper(coalesce(h.payload ->> 'currency', '')) in ('', 'EGP', 'ج.م')
    and (me.p ->> 'total')::numeric > 0
    and (h.created_at at time zone 'Africa/Cairo')::date between p_from and p_to
$$;

-- My part of every item on those bills. weight = raw item share, used to spread the bill's full amount over its items.
create function public.analysis_items(p_uid uuid, p_from date, p_to date)
returns table (src text, bill_id text, day date, place text, name text, units numeric, unit_cents bigint, weight numeric)
language sql stable security definer set search_path = public as $$
  select b.src, b.bill_id, b.day, b.place, i.name, i.units, i.unit_cents, i.amount_cents::numeric
  from analysis_bills(p_uid, p_from, p_to) b
    join group_members m on m.user_id = p_uid
    join expense_items i on i.expense_id = b.bill_id::uuid and i.member_id = m.id and i.kind = 'item' and i.amount_cents > 0
  where b.src = 'group'
  union all
  select b.src, b.bill_id, b.day, b.place, trim(x ->> 'name'),
    round((x -> 'by' ->> (me.idx - 1)::int)::numeric * coalesce((x ->> 'qty')::numeric, 1) / (x ->> 'price')::numeric, 3),
    round((x ->> 'price')::numeric * 100 / coalesce((x ->> 'qty')::numeric, 1))::bigint,
    (x -> 'by' ->> (me.idx - 1)::int)::numeric * 100
  from analysis_bills(p_uid, p_from, p_to) b
    join bill_history h on h.user_id = p_uid and h.local_id = b.bill_id::bigint
    cross join lateral (
      select y.idx from jsonb_array_elements(h.payload -> 'people') with ordinality y(p, idx), profiles pr
      where pr.id = p_uid and (coalesce((y.p ->> 'me')::boolean, false) or lower(trim(y.p ->> 'name')) in
        ('أنا', 'انا', 'me', lower(trim(pr.display_name)), lower(split_part(trim(pr.display_name), ' ', 1))))
      order by coalesce((y.p ->> 'me')::boolean, false) desc, y.idx limit 1) me
    cross join lateral jsonb_array_elements(case when jsonb_typeof(h.payload -> 'items') = 'array' then h.payload -> 'items' else '[]' end) x
  where b.src = 'solo' and (x ->> 'price')::numeric > 0 and coalesce((x ->> 'qty')::numeric, 1) > 0
    and coalesce((x -> 'by' ->> (me.idx - 1)::int)::numeric, 0) > 0
$$;

create function public.get_analysis(p_period text default 'month') returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare
  me uuid := auth.uid(); pro boolean; t date := (now() at time zone 'Africa/Cairo')::date;
  span interval; d0 date; d1 date; p0 date; p_same date; r jsonb; cats jsonb; price jsonb; tax jsonb;
begin
  if me is null then raise exception 'not_authenticated'; end if;
  if not feature_on('analysis', me) then raise exception 'feature_off'; end if;
  case p_period
    when 'month' then d0 := date_trunc('month', t); span := interval '1 month';
    when 'quarter' then d0 := date_trunc('month', t) - interval '2 months'; span := interval '3 months';
    when 'year' then d0 := date_trunc('year', t); span := interval '1 year';
    else raise exception 'bad_period';
  end case;
  d1 := (d0 + span - interval '1 day')::date; p0 := (d0 - span)::date;
  p_same := least(p0 + (t - d0), d0 - 1);   -- the same number of days into the previous period
  pro := is_pro(me);

  with cur as materialized (select * from analysis_bills(me, d0, t)),
       prev as materialized (select * from analysis_bills(me, p0, d0 - 1))
  select jsonb_build_object(
    'period', p_period, 'pro', pro, 'from', d0, 'today', t,
    'days_total', d1 - d0 + 1, 'days_gone', t - d0 + 1, 'prev_days', d0 - p0,
    'mine_cents', (select coalesce(sum(mine_cents), 0) from cur), 'bills', (select count(*) from cur where mine_cents > 0),
    'prev_cents', (select coalesce(sum(mine_cents), 0) from prev),
    'prev_same_cents', (select coalesce(sum(mine_cents), 0) from prev where day <= p_same),
    'prev_same_bills', (select count(*) from prev where day <= p_same and mine_cents > 0),
    'days', (select coalesce(jsonb_agg(jsonb_build_object('i', q.i, 'c', q.c) order by q.i), '[]') from (select day - d0 + 1 as i, sum(mine_cents) as c from cur group by 1) q),
    'prev_line', (select coalesce(jsonb_agg(jsonb_build_object('i', q.i, 'c', q.c) order by q.i), '[]') from (select day - p0 + 1 as i, sum(mine_cents) as c from prev group by 1) q),
    'groups', (select case when count(*) = 0 then null else jsonb_build_object('paid_cents', sum(paid_cents), 'share_cents', sum(mine_cents)) end from cur where src = 'group'),
    'list', (select coalesce(jsonb_agg(jsonb_build_object('title', q.title, 'day', q.day, 'cents', q.mine_cents, 'group', q.src = 'group') order by q.day desc, q.mine_cents desc), '[]')
      from (select * from cur where mine_cents > 0 order by day desc, mine_cents desc limit 100) q))
  into r;

  -- Where the money went: a bill's full amount (service, VAT, tip…) is spread over its items, so categories add up to my total.
  with cur as materialized (select * from analysis_bills(me, d0, t) where mine_cents > 0),
  it as materialized (select * from analysis_items(me, d0, t)),
  w as (select src, bill_id, sum(weight) as w from it group by 1, 2),
  parts as (
    select spend_category(it.name) as k, cur.mine_cents * it.weight / w.w as c
      from it join w using (src, bill_id) join cur using (src, bill_id)
    union all
    select spend_category(cur.title), cur.mine_cents from cur where not exists (select 1 from w where w.src = cur.src and w.bill_id = cur.bill_id))
  select jsonb_agg(jsonb_build_object('k', q.k, 'c', round(q.c)) order by (q.k = 'other'), q.c desc) into cats
  from (select k, sum(c) as c from parts group by k having sum(c) >= 1) q;
  if not exists (select 1 from jsonb_array_elements(coalesce(cats, '[]')) x where x ->> 'k' <> 'other') then cats := null; end if;

  select jsonb_build_object('service_cents', sum(service_cents), 'vat_cents', sum(vat_cents), 'base_cents', sum(mine_cents)) into tax
  from analysis_bills(me, d0, t) where service_cents + vat_cents > 0 having count(*) > 0;

  -- The item that costs me most because its price went up: same name, same place, first price in the last 12 months vs latest.
  with obs as materialized (
    select *, text_key(name) as k from analysis_items(me, (t - interval '12 months')::date, t) where place <> '' and unit_cents > 0),
  keep as (  -- two prices on one day = different sizes under one name, not a price rise
    select place, k from obs group by place, k having count(distinct day) > 1
    except select place, k from obs group by place, k, day having count(distinct unit_cents) > 1),
  ends as (
    select distinct on (place, k) place, k, first_value(unit_cents) over w as old_c, first_value(day) over w as old_day,
      last_value(unit_cents) over w as new_c, last_value(day) over w as new_day, last_value(name) over w as name
    from obs join keep using (place, k)
    window w as (partition by place, k order by day rows between unbounded preceding and unbounded following)),
  cost as (
    select e.*, (select count(*) from obs o where o.place = e.place and o.k = e.k and o.day >= d0) as times,
      (select sum(greatest(o.unit_cents - e.old_c, 0) * o.units) from obs o where o.place = e.place and o.k = e.k and o.day >= d0) as extra
    from ends e where e.new_day >= d0 and e.new_c >= e.old_c * 1.05)
  select jsonb_build_object('name', c.name, 'category', spend_category(c.name),
      'place', (select b.title from analysis_bills(me, c.new_day, c.new_day) b where b.place = c.place limit 1),
      'old_cents', c.old_c, 'old_day', c.old_day, 'new_cents', c.new_c, 'new_day', c.new_day, 'times', c.times, 'extra_cents', round(c.extra),
      'history', (select jsonb_agg(jsonb_build_object('day', o.day, 'cents', o.unit_cents) order by o.day) from (select distinct day, unit_cents from obs where place = c.place and k = c.k) o))
    into price
  from cost c where c.extra > 0 order by c.extra desc, c.new_day desc limit 1;

  if pro then
    r := r || jsonb_build_object('categories', cats, 'tax', tax, 'price', price);
  else
    -- Free learns only that there is something behind the lock, never the values.
    r := r || jsonb_build_object('locked', cats is not null or tax is not null or price is not null);
  end if;
  return r;
end $$;

revoke execute on function public.set_expense_items(uuid, jsonb), public.get_group_summary(uuid, date), public.get_member_summary(uuid, uuid, date),
  public.text_key(text), public.spend_category(text), public.analysis_bills(uuid, date, date), public.analysis_items(uuid, date, date),
  public.get_analysis(text) from public, anon, authenticated;
grant execute on function public.set_expense_items(uuid, jsonb), public.get_group_summary(uuid, date), public.get_member_summary(uuid, uuid, date),
  public.get_analysis(text) to authenticated;
