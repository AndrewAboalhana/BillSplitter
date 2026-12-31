-- The clock of «بيتنا»: one job every 5 minutes. Each step marks what it did, so running it twice (or late) sends nothing twice.
-- Created by Andrew Abo Alhana — AA

-- What Home shows: my home groups, what is missing and the next bill I may see.
create function public.get_home_overview() returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare me uuid := auth.uid(); s boolean; b boolean;
begin
  if me is null then raise exception 'not_authenticated'; end if;
  s := feature_on('home_shopping'); b := feature_on('home_bills');
  if not s and not b then return '[]'; end if;
  return coalesce((select jsonb_agg(jsonb_build_object('group_id', g.id, 'name', g.name, 'currency', g.currency,
      'count', case when s then (select count(*) from shop_items i where i.group_id = g.id and i.got_at is null and i.removed_at is null) else 0 end,
      'items', case when s then coalesce((select jsonb_agg(x.item_key) from (select item_key from shop_items i where i.group_id = g.id and i.got_at is null and i.removed_at is null order by i.urgent desc, i.created_at limit 4) x), '[]') else '[]'::jsonb end,
      'trip', case when s then (select jsonb_build_object('name', p.display_name, 'me', t.user_id = me) from shop_trips t join profiles p on p.id = t.user_id where t.group_id = g.id and t.ended_at is null order by t.user_id = me desc, t.created_at desc limit 1) end,
      'bill', case when b then (select jsonb_build_object('id', h.id, 'kind', h.kind, 'name', h.name, 'cents', h.cents, 'due', h.due_on, 'cycle', h.cycle, 'today', cairo_today(), 'only_us', h.only_us,
          'mine', exists (select 1 from home_bill_people p join group_members m on m.id = p.member_id where p.bill_id = h.id and m.user_id = me
            and (h.claimed_by is null or h.claimed_by = m.id) and not exists (select 1 from home_bill_payments y where y.bill_id = h.id and y.cycle = h.cycle and y.member_id = m.id)))
        from home_bills h where h.group_id = g.id and h.closed_at is null and bill_visible(h) order by h.due_on, h.created_at limit 1) end) order by hg.created_at)
    from home_groups hg join groups g on g.id = hg.group_id where hg.is_on and is_group_member(g.id)), '[]');
end $$;

create function public.home_tick() returns jsonb
language plpgsql security definer set search_path = public as $$
declare r record; m record; b home_bills; h int := extract(hour from now() at time zone 'Africa/Cairo'); d date := cairo_today(); n_urgent int := 0; n_bills int := 0; n_digest int := 0; n_remind int := 0; n_suggest int := 0; late int; backoff int; ok boolean;
begin
  if not pg_try_advisory_xact_lock(hashtext('home_tick')) then return '{"busy": true}'; end if;

  -- 1. urgent, nobody answered: once more, then tell whoever asked
  for r in select id, urgent_step from shop_items where urgent and urgent_step in (1, 2) and claimed_by is null and got_at is null and removed_at is null
      and urgent_at <= now() - make_interval(mins => setting('urgent_repeat_min')::int * urgent_step) loop
    if r.urgent_step = 1 then update shop_items set urgent_step = 2 where id = r.id; perform shop_send_urgent(r.id, true);
    else perform shop_tell_nobody(r.id); end if;
    n_urgent := n_urgent + 1;
  end loop;

  -- 2. bills: reminders somebody scheduled, then the automatic ones
  for r in update home_bill_nudges set sent = true where not sent and send_at <= now() returning * loop
    select * into b from home_bills where id = r.bill_id and closed_at is null and cycle = r.cycle;
    if found then n_bills := n_bills + bill_send(b, r.by_user, r.polite, false); end if;
  end loop;
  if h >= setting('bill_hour') and h < setting('bill_hour') + 3 then
    for b in select * from home_bills where closed_at is null and auto_remind and auto_on is distinct from d and nudged_on is distinct from d
        and (due_on in (d, d + setting('bill_before_days')::int) or (due_on < d and (d - due_on) % setting('bill_late_every_days')::int = 0 and late_count < setting('bill_late_max'))) order by due_on loop
      update home_bills set auto_on = d, late_count = late_count + case when due_on < d then 1 else 0 end where id = b.id;
      n_bills := n_bills + bill_send(b, null, false, true);
    end loop;
  end if;

  -- 3. things bought weekly come back by themselves
  insert into shop_items (group_id, item_key, name_ar, name_en, place, qty, unit, note, weekly, added_by, announced)
  select i.group_id, i.item_key, i.name_ar, i.name_en, i.place, i.qty, i.unit, i.note, true, i.added_by, true
  from (select distinct on (group_id, item_key) * from shop_items where got_at is not null order by group_id, item_key, got_at desc) i
    join home_groups g on g.group_id = i.group_id and g.is_on
  where i.weekly and (i.got_at at time zone 'Africa/Cairo')::date <= d - 7 and i.got_at > now() - interval '30 days'
    and not exists (select 1 from shop_items o where o.group_id = i.group_id and o.item_key = i.item_key and (o.created_at > i.got_at and o.id <> i.id or (o.got_at is null and o.removed_at is null)))
  on conflict do nothing;

  -- 4. "Mum added 5 things": one notification once she stops adding
  for r in select i.group_id, i.added_by, count(*)::int as n, string_agg(shop_public_name(i, true), '، ' order by i.created_at) as ar, string_agg(shop_public_name(i, false), ', ' order by i.created_at) as en, array_agg(i.id) as ids
      from shop_items i where not i.announced and i.got_at is null and i.removed_at is null
      group by 1, 2 having max(i.created_at) <= now() - make_interval(mins => setting('shop_digest_min')::int) loop
    update shop_items set announced = true where id = any (r.ids);
    for m in select gm.user_id, coalesce((select display_name from profiles where id = r.added_by), 'حد') as who from group_members gm join home_groups hg on hg.group_id = gm.group_id and hg.is_on
        where gm.group_id = r.group_id and gm.user_id is not null and gm.removed_at is null and gm.user_id is distinct from r.added_by
          and not exists (select 1 from shop_trips t where t.group_id = gm.group_id and t.user_id = gm.user_id and t.ended_at is null) loop
      if home_notify(m.user_id, r.group_id, 'home_shopping', 'items', 'shop_added',
        m.who || case when r.n = 1 then ' ضاف حاجة' when r.n = 2 then ' ضاف حاجتين' when r.n <= 10 then ' ضاف ' || r.n || ' حاجات' else ' ضاف ' || r.n || ' حاجة' end,
        m.who || ' added ' || r.n || case when r.n = 1 then ' thing' else ' things' end, r.ar, r.en, jsonb_build_object('route', 'home_shop', 'tag', 'shop:' || r.group_id), 'quiet') then n_digest := n_digest + 1; end if;
    end loop;
  end loop;

  -- 5. still on the list: the evening after, then every few days, then ask if it is still needed
  if h = setting('shop_remind_hour') then
    for r in select i.group_id, count(*)::int as n, string_agg(shop_public_name(i, true), '، ' order by i.created_at) as ar, string_agg(shop_public_name(i, false), ', ' order by i.created_at) as en,
          array_agg(i.id) as ids, bool_and(i.reminds >= setting('shop_remind_max')) as stale
        from shop_items i join home_groups hg on hg.group_id = i.group_id and hg.is_on
        where i.got_at is null and i.removed_at is null and i.claimed_by is null and (i.created_at at time zone 'Africa/Cairo')::date < d and i.reminds <= setting('shop_remind_max')
          and (i.reminded_on is null or d - i.reminded_on >= setting('shop_remind_every_days'))
          and not exists (select 1 from shop_trips t where t.group_id = i.group_id and t.ended_at is null)
        group by i.group_id loop
      update shop_items set reminds = reminds + 1, reminded_on = d where id = any (r.ids);
      for m in select user_id from group_members where group_id = r.group_id and user_id is not null and removed_at is null loop
        if home_notify(m.user_id, r.group_id, 'home_shopping', 'items', 'shop_remind',
          case when r.stale then 'لسه محتاجينها؟' else 'لسه ناقص البيت ' || case when r.n = 1 then 'حاجة' when r.n = 2 then 'حاجتين' when r.n <= 10 then r.n || ' حاجات' else r.n || ' حاجة' end end,
          case when r.stale then 'Still needed?' else 'Home still needs ' || r.n || case when r.n = 1 then ' thing' else ' things' end end, r.ar, r.en,
          jsonb_build_object('route', 'home_shop', 'tag', 'shop:' || r.group_id), 'activity', true) then n_remind := n_remind + 1; end if;
      end loop;
    end loop;
  end if;

  -- 6. "are you sure home needs nothing?": names what usually runs out by now, to whoever writes the list most
  if h = setting('suggest_hour') and setting('suggest_per_week') > 0 then
    for r in select hg.group_id, hg.suggest_on, x.keys from home_groups hg
        cross join lateral (select array_agg(q.item_key order by q.times desc) as keys from (select * from shop_rhythm(hg.group_id) s where s.due order by s.times desc limit 5) q) x
        where hg.is_on and x.keys is not null and not exists (select 1 from shop_trips t where t.group_id = hg.group_id and t.ended_at is null) loop
      -- three in a row without an answer: half as often
      select case when count(*) = 3 and bool_and(answer is null) then 2 else 1 end into backoff from (select answer from shop_suggestions where group_id = r.group_id order by sent_at desc limit 3) q;
      if r.suggest_on is not null and d - r.suggest_on < ceil(7.0 / setting('suggest_per_week')) * backoff then continue; end if;
      for m in select i.added_by as user_id from shop_items i where i.group_id = r.group_id and i.added_by is not null and i.created_at > now() - interval '60 days' and is_member_user(r.group_id, i.added_by)
          and feature_on('home_suggest', i.added_by) group by 1 order by count(*) desc limit 1 loop
        select home_notify(m.user_id, r.group_id, 'home_shopping', 'suggest', 'shop_suggest', 'متأكد البيت مش محتاج حاجة؟', 'Sure home needs nothing?',
          'غالباً قرب يخلص: ' || string_agg(l.ar, '، '), 'Probably running out: ' || string_agg(l.en, ', '),
          jsonb_build_object('route', 'home_shop', 'keys', to_jsonb(r.keys), 'tag', 'suggest:' || r.group_id, 'actions', 'add_due,have_due'), 'activity', true) into ok
        from (select distinct on (k.o) k.o, shop_public_name(i, true) as ar, shop_public_name(i, false) as en from unnest(r.keys) with ordinality k(key, o)
              join shop_items i on i.group_id = r.group_id and i.item_key = k.key order by k.o, i.created_at desc) l;
        if ok then
          insert into shop_suggestions (group_id, user_id, keys) values (r.group_id, m.user_id, r.keys);
          update home_groups set suggest_on = d where group_id = r.group_id;
          n_suggest := n_suggest + 1;
        end if;
      end loop;
    end loop;
  end if;

  -- 7. tidy up: forgotten trips, history nobody needs
  update shop_trips set ended_at = now() where ended_at is null and leaves_at < now() - interval '4 hours';
  delete from shop_items where coalesce(got_at, removed_at) < now() - interval '400 days';
  delete from home_bill_nudges where sent and send_at < now() - interval '30 days';
  return jsonb_build_object('urgent', n_urgent, 'bills', n_bills, 'digest', n_digest, 'remind', n_remind, 'suggest', n_suggest);
end $$;

-- ------------------------------------------------------------ grants: the app may call only these
do $$ declare f record; begin
  for f in select p.oid::regprocedure as sig from pg_proc p join pg_namespace s on s.oid = p.pronamespace where s.nspname = 'public' and p.proname = any (array[
    'cairo_today', 'home_guard', 'my_name', 'is_quiet_now', 'home_notify', 'shop_public_name', 'shop_send_urgent', 'home_ready', 'shop_rhythm', 'shop_item_guard', 'shop_tell_nobody', 'equal_splits',
    'bill_visible', 'bill_guard', 'due_words', 'bill_send', 'bill_tell', 'is_member_user', 'home_tick',
    'set_home_group', 'set_home_prefs', 'get_shopping', 'get_shop_photos', 'shop_add', 'shop_remove', 'shop_restore', 'shop_got', 'shop_claim', 'shop_decline', 'shop_swap', 'shop_save_custom', 'shop_learn_word',
    'shop_start_trip', 'shop_end_trip', 'shop_answer_suggestion', 'get_home_bills', 'save_home_bill', 'remove_home_bill', 'claim_home_bill', 'pay_home_bill', 'nudge_home_bill', 'get_home_overview']) loop
    execute 'revoke all on function ' || f.sig || ' from public, anon, authenticated';
  end loop;
  for f in select p.oid::regprocedure as sig from pg_proc p join pg_namespace s on s.oid = p.pronamespace where s.nspname = 'public' and p.proname = any (array[
    'set_home_group', 'set_home_prefs', 'get_shopping', 'get_shop_photos', 'shop_add', 'shop_remove', 'shop_restore', 'shop_got', 'shop_claim', 'shop_decline', 'shop_swap', 'shop_save_custom', 'shop_learn_word',
    'shop_start_trip', 'shop_end_trip', 'shop_answer_suggestion', 'get_home_bills', 'save_home_bill', 'remove_home_bill', 'claim_home_bill', 'pay_home_bill', 'nudge_home_bill', 'get_home_overview']) loop
    execute 'grant execute on function ' || f.sig || ' to authenticated';
  end loop;
end $$;

do $$ begin
  if exists (select 1 from pg_available_extensions where name = 'pg_cron') then
    create extension if not exists pg_cron;
    perform cron.schedule('home-tick', '*/5 * * * *', 'select public.home_tick()');
  end if;
end $$;
