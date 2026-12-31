-- "Can't find Roumy cheese, is Cheddar OK?": the question stays on the item until whoever wanted it answers, in the app or from the notification.
-- Created by Andrew Abo Alhana — AA
alter table public.shop_items add column if not exists ask_with jsonb;   -- {key, ar, en, place, qty, unit}
alter table public.shop_items add column if not exists ask_by uuid references public.profiles (id) on delete set null;

create or replace function public.shop_swap(p_item uuid, p_with jsonb, p_ask boolean) returns void
language plpgsql security definer set search_path = public as $$
declare i shop_items := shop_item_guard(p_item); who text := my_name();
begin
  if i.got_at is not null then raise exception 'already_got'; end if;
  if not text_allowed(p_with ->> 'ar') or not text_allowed(p_with ->> 'en') then raise exception 'name_not_allowed'; end if;
  if coalesce(p_with ->> 'key', '') !~ '^([a-z0-9-]{1,60}|c:[0-9a-f-]{36})$' or char_length(coalesce(p_with ->> 'ar', '')) not between 1 and 40
    or char_length(coalesce(p_with ->> 'en', '')) not between 1 and 40 or pg_column_size(p_with) > 600 then raise exception 'invalid_items'; end if;
  if exists (select 1 from shop_items where group_id = i.group_id and item_key = p_with ->> 'key' and got_at is null and removed_at is null) then raise exception 'already_on_list'; end if;
  if p_ask then
    if i.added_by is null or i.added_by = auth.uid() then raise exception 'invalid'; end if;
    update shop_items set ask_with = p_with, ask_by = auth.uid() where id = i.id;
    perform home_notify(i.added_by, i.group_id, 'home_shopping', 'items', 'shop_ask', who || ' مش لاقي ' || shop_public_name(i, true), who || ' can''t find ' || shop_public_name(i, false),
      'ينفع ' || (p_with ->> 'ar') || '؟', 'Is ' || (p_with ->> 'en') || ' OK?',
      jsonb_build_object('route', 'home_shop', 'item_id', i.id, 'tag', 'item:' || i.id, 'actions', 'swap_yes,swap_no'), 'urgent');
    return;
  end if;
  update shop_items set item_key = p_with ->> 'key', name_ar = p_with ->> 'ar', name_en = p_with ->> 'en', place = p_with ->> 'place',
    qty = (p_with ->> 'qty')::numeric, unit = p_with ->> 'unit', ask_with = null, ask_by = null where id = i.id;
end $$;

-- «ماشي» / «لأ». The shopper hears the answer at once.
create function public.shop_answer_swap(p_item uuid, p_yes boolean) returns void
language plpgsql security definer set search_path = public as $$
declare i shop_items := shop_item_guard(p_item); w jsonb;
begin
  w := i.ask_with;
  if w is null or i.got_at is not null then return; end if;  -- answered already, or bought meanwhile
  if i.ask_by is not distinct from auth.uid() then raise exception 'forbidden'; end if;
  update shop_items set ask_with = null, ask_by = null where id = i.id;
  if p_yes then
    if exists (select 1 from shop_items where group_id = i.group_id and item_key = w ->> 'key' and got_at is null and removed_at is null) then raise exception 'already_on_list'; end if;
    update shop_items set item_key = w ->> 'key', name_ar = w ->> 'ar', name_en = w ->> 'en', place = w ->> 'place', qty = (w ->> 'qty')::numeric, unit = w ->> 'unit' where id = i.id;
  end if;
  perform home_notify(i.ask_by, i.group_id, 'home_shopping', 'items', 'shop_answer', my_name() || case when p_yes then ': ماشي، هات ' || (w ->> 'ar') else ': لأ، بلاش ' || (w ->> 'ar') end,
    my_name() || case when p_yes then ': yes, get ' || (w ->> 'en') else ': no, not ' || (w ->> 'en') end, shop_public_name(i, true), shop_public_name(i, false),
    jsonb_build_object('route', 'home_shop', 'item_id', i.id, 'tag', 'item:' || i.id), 'activity');
end $$;

create or replace function public.get_shopping(p_group uuid) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform home_guard(p_group, 'home_shopping', false);
  return jsonb_build_object(
    'on', home_ready(p_group), 'writable', group_is_writable(p_group), 'name', (select name from groups where id = p_group), 'currency', (select currency from groups where id = p_group),
    'members', (select count(*) from group_members where group_id = p_group and removed_at is null),
    'items', coalesce((select jsonb_agg(jsonb_build_object('id', i.id, 'key', i.item_key, 'ar', i.name_ar, 'en', i.name_en, 'place', i.place, 'qty', i.qty, 'unit', i.unit,
        'note', i.note, 'urgent', i.urgent, 'weekly', i.weekly, 'by', i.added_by, 'claimed', i.claimed_by, 'got', i.got_at is not null, 'trip', i.trip_id, 'ask', i.ask_with, 'ask_by', i.ask_by) order by i.created_at)
      from shop_items i where i.group_id = p_group and i.removed_at is null
        and (i.got_at is null or exists (select 1 from shop_trips t where t.id = i.trip_id and t.ended_at is null))), '[]'),
    'customs', coalesce((select jsonb_agg(jsonb_build_object('key', 'c:' || c.id, 'name', c.name, 'place', c.place, 'photo_ver', c.photo_ver) order by c.created_at) from shop_customs c where c.group_id = p_group), '[]'),
    'trips', coalesce((select jsonb_agg(jsonb_build_object('id', t.id, 'user_id', t.user_id, 'me', t.user_id = auth.uid(), 'places', t.places, 'leaves_at', t.leaves_at)) from shop_trips t where t.group_id = p_group and t.ended_at is null), '[]'),
    'usual', coalesce((select jsonb_agg(r.item_key order by r.times desc, r.item_key) from (select * from shop_rhythm(p_group) order by times desc, item_key limit 24) r), '[]'),
    'due', coalesce((select jsonb_agg(r.item_key order by r.times desc) from shop_rhythm(p_group) r where r.due), '[]'),
    'words', coalesce((select jsonb_object_agg(w.phrase, w.item_key) from shop_words w where w.group_id = p_group), '{}'),
    'people', coalesce((select jsonb_agg(jsonb_build_object('user_id', p.id, 'name', p.display_name, 'avatar_ver', p.avatar_ver, 'me', p.id = auth.uid()) order by m.joined_at)
      from group_members m join profiles p on p.id = m.user_id where m.group_id = p_group and m.removed_at is null), '[]'));
end $$;

revoke all on function public.shop_answer_swap(uuid, boolean) from public, anon, authenticated;
grant execute on function public.shop_answer_swap(uuid, boolean) to authenticated;

-- Home card and tab badge: who the next bill is on, who took it, and how many bills are late, today or tomorrow.
create or replace function public.get_home_overview() returns jsonb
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
      'soon', case when b then (select count(*) from home_bills h where h.group_id = g.id and h.closed_at is null and h.due_on <= cairo_today() + 1 and bill_visible(h)) else 0 end,
      'bill', case when b then (select jsonb_build_object('id', h.id, 'kind', h.kind, 'name', h.name, 'cents', h.cents, 'due', h.due_on, 'cycle', h.cycle, 'today', cairo_today(), 'only_us', h.only_us, 'shared', h.shared,
          'people', (select jsonb_agg(jsonb_build_object('name', coalesce(q.display_name, m.ghost_name), 'me', m.user_id is not distinct from me) order by m.joined_at, m.id)
            from home_bill_people p join group_members m on m.id = p.member_id left join profiles q on q.id = m.user_id where p.bill_id = h.id),
          'paid', (select count(*) from home_bill_payments y where y.bill_id = h.id and y.cycle = h.cycle),
          'claimed', (select jsonb_build_object('name', coalesce(q.display_name, m.ghost_name), 'me', m.user_id is not distinct from me) from group_members m left join profiles q on q.id = m.user_id where m.id = h.claimed_by),
          'mine', exists (select 1 from home_bill_people p join group_members m on m.id = p.member_id where p.bill_id = h.id and m.user_id = me
            and (h.claimed_by is null or h.claimed_by = m.id) and not exists (select 1 from home_bill_payments y where y.bill_id = h.id and y.cycle = h.cycle and y.member_id = m.id)))
        from home_bills h where h.group_id = g.id and h.closed_at is null and bill_visible(h) order by h.due_on, h.created_at limit 1) end) order by hg.created_at)
    from home_groups hg join groups g on g.id = hg.group_id where hg.is_on and is_group_member(g.id)), '[]');
end $$;
