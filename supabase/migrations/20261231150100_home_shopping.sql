-- «هات معاك»: a shared shopping list inside a home group. Reads and writes go through these functions only (no table grants).
-- Items keep their history (got_at), so "how often do we buy milk?" is a plain query: no AI.
-- Created by Andrew Abo Alhana — AA

create table public.home_groups (
  group_id   uuid primary key references public.groups (id) on delete cascade,
  is_on      boolean not null default true,
  created_at timestamptz not null default now(),
  suggest_on date  -- last day "are you sure home needs nothing?" went out
);

-- Items the household added itself. photo = small JPEG, base64, loaded on its own (get_shop_photos).
create table public.shop_customs (
  id         uuid primary key default gen_random_uuid(),
  group_id   uuid not null references public.groups (id) on delete cascade,
  name       text not null check (char_length(name) between 1 and 40),
  place      text not null default 'grocery' check (place in ('grocery', 'veg', 'bakery', 'butcher', 'fish', 'attar', 'pharmacy', 'home')),
  photo      text check (photo is null or (char_length(photo) <= 40000 and photo ~ '^[A-Za-z0-9+/=]+$')),
  photo_ver  int not null default 0,
  created_by uuid references public.profiles (id) on delete set null,
  created_at timestamptz not null default now()
);
create unique index shop_customs_name on public.shop_customs (group_id, lower(name));

create table public.shop_items (
  id          uuid primary key default gen_random_uuid(),
  group_id    uuid not null references public.groups (id) on delete cascade,
  item_key    text not null check (item_key ~ '^[a-z0-9-]{1,60}$' or item_key ~ '^c:[0-9a-f-]{36}$'),  -- catalogue slug, or c:<shop_customs.id>
  name_ar     text not null check (char_length(name_ar) between 1 and 40),
  name_en     text not null check (char_length(name_en) between 1 and 40),
  place       text not null check (place in ('grocery', 'veg', 'bakery', 'butcher', 'fish', 'attar', 'pharmacy', 'home')),
  qty         numeric(9, 3) not null check (qty > 0 and qty <= 100000),
  unit        text not null check (unit in ('kg', 'l', 'egg', 'pc', 'pk', 'bn', 'lf', 'egp')),
  note        text not null default '' check (char_length(note) <= 120),
  urgent      boolean not null default false,
  weekly      boolean not null default false,
  added_by    uuid references public.profiles (id) on delete set null,
  created_at  timestamptz not null default clock_timestamp(),  -- keeps the order of items added together
  claimed_by  uuid references public.profiles (id) on delete set null,
  got_by      uuid references public.profiles (id) on delete set null,
  got_at      timestamptz,
  removed_at  timestamptz,
  trip_id     uuid,
  announced   boolean not null default false,
  urgent_at   timestamptz,
  urgent_step int not null default 0,   -- 1 sent, 2 repeated, 3 requester told
  reminds     int not null default 0,
  reminded_on date
);
create unique index shop_items_open on public.shop_items (group_id, item_key) where got_at is null and removed_at is null;
create index shop_items_history on public.shop_items (group_id, item_key, got_at) where got_at is not null;

create table public.shop_declines (
  item_id uuid not null references public.shop_items (id) on delete cascade,
  user_id uuid not null references public.profiles (id) on delete cascade,
  primary key (item_id, user_id)
);

create table public.shop_trips (
  id         uuid primary key default gen_random_uuid(),
  group_id   uuid not null references public.groups (id) on delete cascade,
  user_id    uuid not null references public.profiles (id) on delete cascade,
  places     text[] not null,
  leaves_at  timestamptz not null,
  created_at timestamptz not null default now(),
  ended_at   timestamptz
);
create unique index shop_trips_open on public.shop_trips (group_id, user_id) where ended_at is null;

-- "كريمة لوتس" = c:<id>: words this home taught the app (a correction, or one AI answer), so nobody pays for them twice.
create table public.shop_words (
  group_id uuid not null references public.groups (id) on delete cascade,
  phrase   text not null check (char_length(phrase) between 2 and 60),
  item_key text not null check (char_length(item_key) between 1 and 60),
  primary key (group_id, phrase)
);

-- "We still have it" pushes the next guess further.
create table public.shop_pace (
  group_id uuid not null references public.groups (id) on delete cascade,
  item_key text not null,
  factor   numeric(5, 2) not null default 1,
  not_before date,
  primary key (group_id, item_key)
);
create table public.shop_suggestions (
  id       uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups (id) on delete cascade,
  user_id  uuid not null references public.profiles (id) on delete cascade,
  keys     text[] not null,
  sent_at  timestamptz not null default now(),
  answer   text check (answer in ('add', 'have'))
);
create index shop_suggestions_group on public.shop_suggestions (group_id, sent_at desc);

-- What each person wants to hear about. No row = everything on.
create table public.home_prefs (
  user_id uuid primary key references public.profiles (id) on delete cascade,
  urgent  boolean not null default true,
  items   boolean not null default true,
  bills   boolean not null default true,
  suggest boolean not null default true
);

do $$ declare t text; begin
  foreach t in array array['home_groups', 'shop_customs', 'shop_items', 'shop_declines', 'shop_trips', 'shop_words', 'shop_pace', 'shop_suggestions', 'home_prefs'] loop
    execute format('alter table public.%I enable row level security', t);
    execute format('revoke all on public.%I from anon, authenticated', t);
  end loop;
end $$;

-- ------------------------------------------------------------ helpers
create function public.cairo_today() returns date language sql stable as $$ select (now() at time zone 'Africa/Cairo')::date $$;

create function public.home_guard(p_group uuid, p_flag text, p_write boolean default true) returns void
language plpgsql stable security definer set search_path = public as $$
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  if not is_group_member(p_group) then raise exception 'forbidden'; end if;
  if not feature_on(p_flag) then raise exception 'feature_off'; end if;
  if p_write and not group_is_writable(p_group) then raise exception 'group_read_only'; end if;
end $$;

create function public.my_name() returns text language sql stable security definer set search_path = public as $$
  select coalesce((select display_name from profiles where id = auth.uid()), 'حد')
$$;

-- ------------------------------------------------------------ notifications
alter table public.notifications drop constraint if exists notifications_kind_check;
alter table public.notifications add constraint notifications_kind_check
  check (kind in ('expense_added', 'settlement', 'due_soon', 'reminder', 'announcement', 'payment_claim', 'payment_rejected',
                  'shop_added', 'shop_urgent', 'shop_answer', 'shop_trip', 'shop_ask', 'shop_remind', 'shop_suggest',
                  'bill_new', 'bill_due', 'bill_answer'));

create function public.is_quiet_now() returns boolean language sql stable security definer set search_path = public as $$
  with h as (select extract(hour from now() at time zone 'Africa/Cairo')::int as h, setting('quiet_from')::int as f, setting('quiet_to')::int as t)
  select case when f = t then false when f > t then h >= f or h < t else h >= f and h < t end from h
$$;

-- One person, one notification. p_pref = the switch it belongs to. p_channel: urgent (sound, over anything) / activity / quiet (no sound).
-- p_auto = nobody pressed anything: those are capped per day. Returns whether it was sent.
create function public.home_notify(p_user uuid, p_group uuid, p_flag text, p_pref text, p_kind text, p_title_ar text, p_title_en text,
  p_body_ar text, p_body_en text, p_data jsonb, p_channel text, p_auto boolean default false) returns boolean
language plpgsql security definer set search_path = public as $$
declare ch text := p_channel;
begin
  if p_user is null or not feature_on(p_flag, p_user) then return false; end if;
  if exists (select 1 from home_prefs where user_id = p_user and not case p_pref when 'urgent' then urgent when 'items' then items when 'bills' then bills else suggest end) then return false; end if;
  if p_auto and (select count(*) from notifications where user_id = p_user and data ->> 'auto' = '1'
      and created_at >= (cairo_today()::timestamp at time zone 'Africa/Cairo')) >= setting('home_push_per_day') then return false; end if;
  if ch = 'activity' and is_quiet_now() then ch := 'quiet'; end if;
  insert into notifications (user_id, group_id, kind, title_ar, title_en, body_ar, body_en, data)
  values (p_user, p_group, p_kind, left(p_title_ar, 120), left(p_title_en, 120), left(p_body_ar, 240), left(p_body_en, 240),
    p_data || jsonb_build_object('channel', ch) || case when p_auto then '{"auto": "1"}'::jsonb else '{}'::jsonb end);
  return true;
end $$;

-- Pharmacy items are never named in a notification: phones show those on the lock screen.
create function public.shop_public_name(i public.shop_items, p_ar boolean) returns text language sql immutable as $$
  select case when i.place = 'pharmacy' then case when p_ar then 'حاجة من الصيدلية' else 'something from the pharmacy' end
    when p_ar then i.name_ar else i.name_en end
$$;

create function public.shop_send_urgent(p_item uuid, p_again boolean default false) returns void
language plpgsql security definer set search_path = public as $$
declare i shop_items; who text; g text; m record;
begin
  select * into i from shop_items where id = p_item;
  select name into g from groups where id = i.group_id;
  who := coalesce((select display_name from profiles where id = i.added_by), 'حد');
  for m in select user_id from group_members where group_id = i.group_id and user_id is not null and removed_at is null and user_id is distinct from i.added_by
      and not exists (select 1 from shop_declines d where d.item_id = i.id and d.user_id = group_members.user_id) loop
    perform home_notify(m.user_id, i.group_id, 'home_shopping', 'urgent', 'shop_urgent',
      'ضروري: ' || shop_public_name(i, true), 'Urgent: ' || shop_public_name(i, false),
      who || case when p_again then ' · لسه محدش رد' else ' · ' || g end, who || case when p_again then ' · nobody has replied yet' else ' · ' || g end,
      jsonb_build_object('route', 'home_shop', 'item_id', i.id, 'tag', 'item:' || i.id, 'actions', 'claim,decline'), 'urgent');
  end loop;
end $$;

-- ------------------------------------------------------------ setup
create function public.set_home_group(p_group uuid, p_on boolean) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not (feature_on('home_shopping') or feature_on('home_bills')) then raise exception 'feature_off'; end if;
  perform home_guard(p_group, 'groups');
  insert into home_groups (group_id, is_on) values (p_group, p_on) on conflict (group_id) do update set is_on = excluded.is_on;
end $$;

create function public.home_ready(p_group uuid) returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from home_groups where group_id = p_group and is_on)
$$;

create function public.set_home_prefs(p_urgent boolean, p_items boolean, p_bills boolean, p_suggest boolean) returns void
language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  insert into home_prefs values (auth.uid(), p_urgent, p_items, p_bills, p_suggest)
  on conflict (user_id) do update set urgent = excluded.urgent, items = excluded.items, bills = excluded.bills, suggest = excluded.suggest;
end $$;

-- ------------------------------------------------------------ how often this home buys things
-- due = it usually runs out by now. Needs suggest_min_buys buying days; the middle gap ignores one odd week.
create function public.shop_rhythm(p_group uuid) returns table (item_key text, times int, gap numeric, last_on date, due boolean)
language sql stable security definer set search_path = public as $$
  with d as (select distinct i.item_key, (i.got_at at time zone 'Africa/Cairo')::date as day from shop_items i
             where i.group_id = p_group and i.got_at > now() - interval '180 days'),
  g as (select d.item_key, d.day, d.day - lag(d.day) over (partition by d.item_key order by d.day) as gap from d),
  s as (select g.item_key, count(*)::int as times, (percentile_cont(0.5) within group (order by g.gap))::numeric as gap, max(g.day) as last_on from g group by 1)
  select s.item_key, s.times, s.gap, s.last_on,
    s.times >= setting('suggest_min_buys') and s.gap is not null
      and cairo_today() - s.last_on >= ceil(s.gap * coalesce(p.factor, 1))
      and cairo_today() - s.last_on <= greatest(s.gap * 4, 21)  -- long gone = they stopped buying it
      and (p.not_before is null or p.not_before <= cairo_today())
      and not exists (select 1 from shop_items o where o.group_id = p_group and o.item_key = s.item_key and o.got_at is null and o.removed_at is null)
  from s left join shop_pace p on p.group_id = p_group and p.item_key = s.item_key
$$;

-- ------------------------------------------------------------ read
create function public.get_shopping(p_group uuid) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform home_guard(p_group, 'home_shopping', false);
  return jsonb_build_object(
    'on', home_ready(p_group), 'writable', group_is_writable(p_group),
    'items', coalesce((select jsonb_agg(jsonb_build_object('id', i.id, 'key', i.item_key, 'ar', i.name_ar, 'en', i.name_en, 'place', i.place, 'qty', i.qty, 'unit', i.unit,
        'note', i.note, 'urgent', i.urgent, 'weekly', i.weekly, 'by', i.added_by, 'claimed', i.claimed_by, 'got', i.got_at is not null, 'trip', i.trip_id) order by i.created_at)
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

create function public.get_shop_photos(p_group uuid, p_keys text[]) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform home_guard(p_group, 'home_shopping', false);
  return coalesce((select jsonb_object_agg('c:' || id, photo) from shop_customs where group_id = p_group and photo is not null and 'c:' || id = any (p_keys[1:30])), '{}');
end $$;

-- ------------------------------------------------------------ write
-- p_items: [{key, ar, en, place, qty, unit, note?, urgent?, weekly?}]. An item already on the list is updated, never doubled.
-- Returns {"added": n, "urgent_capped": bool}.
create function public.shop_add(p_group uuid, p_items jsonb) returns jsonb
language plpgsql security definer set search_path = public as $$
declare x jsonb; me uuid := auth.uid(); r shop_items; was shop_items; urg boolean; capped boolean := false; n int := 0; t record; who text := my_name();
begin
  perform home_guard(p_group, 'home_shopping');
  if not home_ready(p_group) then raise exception 'not_home'; end if;
  if jsonb_typeof(p_items) is distinct from 'array' or jsonb_array_length(p_items) not between 1 and 60 then raise exception 'invalid_items'; end if;
  perform 1 from home_groups where group_id = p_group for update;
  if (select count(*) from shop_items where group_id = p_group and got_at is null and removed_at is null) + jsonb_array_length(p_items) > setting('shop_max_open') then raise exception 'list_full'; end if;
  for x in select * from jsonb_array_elements(p_items) loop
    if not (text_allowed(x ->> 'ar') and text_allowed(x ->> 'en') and text_allowed(x ->> 'note')) then raise exception 'name_not_allowed'; end if;
    if x ->> 'key' like 'c:%' and not exists (select 1 from shop_customs where group_id = p_group and 'c:' || id = x ->> 'key') then raise exception 'invalid_items'; end if;
    select * into was from shop_items where group_id = p_group and item_key = x ->> 'key' and got_at is null and removed_at is null;
    urg := coalesce((x ->> 'urgent')::boolean, false) and feature_on('home_urgent');
    if urg and not coalesce(was.urgent, false) and (select count(*) from shop_items where added_by = me and urgent_at >= (cairo_today()::timestamp at time zone 'Africa/Cairo')) >= setting('urgent_per_day') then
      urg := false; capped := true;
    end if;
    insert into shop_items as i (group_id, item_key, name_ar, name_en, place, qty, unit, note, urgent, weekly, added_by, urgent_at)
    values (p_group, x ->> 'key', trim(x ->> 'ar'), trim(coalesce(nullif(x ->> 'en', ''), x ->> 'ar')), x ->> 'place', (x ->> 'qty')::numeric, x ->> 'unit',
      trim(coalesce(x ->> 'note', '')), urg, coalesce((x ->> 'weekly')::boolean, false), me, case when urg then now() end)
    on conflict (group_id, item_key) where got_at is null and removed_at is null do update set
      qty = excluded.qty, unit = excluded.unit, note = case when x ? 'note' then excluded.note else i.note end,
      weekly = case when x ? 'weekly' then excluded.weekly else i.weekly end,
      urgent = case when x ? 'urgent' then excluded.urgent else i.urgent end,
      urgent_at = case when excluded.urgent and not i.urgent then now() else i.urgent_at end
    returning * into r;
    if was.id is null then n := n + 1; end if;
    if r.urgent and r.claimed_by is null and not coalesce(was.urgent, false) then
      -- whoever marks it is the one waiting for it
      update shop_items set added_by = me, urgent_step = 1, urgent_at = now(), announced = true where id = r.id;
      delete from shop_declines where item_id = r.id;
      perform shop_send_urgent(r.id);
    elsif was.id is null then
      -- someone is out buying right now: tell them at once, everyone else gets the digest
      for t in select * from shop_trips where group_id = p_group and ended_at is null and user_id <> me and r.place = any (places) loop
        perform home_notify(t.user_id, p_group, 'home_shopping', 'items', 'shop_added', who || ': ' || shop_public_name(r, true), who || ': ' || shop_public_name(r, false),
          'اتضافت وإنت بره', 'Added while you are out', jsonb_build_object('route', 'home_shop', 'tag', 'item:' || r.id), 'activity');
      end loop;
    end if;
  end loop;
  return jsonb_build_object('added', n, 'urgent_capped', capped);
end $$;

create function public.shop_item_guard(p_item uuid) returns public.shop_items
language plpgsql security definer set search_path = public as $$
declare i shop_items;
begin
  select * into i from shop_items where id = p_item for update;
  if not found or i.removed_at is not null then raise exception 'not_found'; end if;
  perform home_guard(i.group_id, 'home_shopping');
  return i;
end $$;

create function public.shop_remove(p_item uuid) returns void
language plpgsql security definer set search_path = public as $$
declare i shop_items := shop_item_guard(p_item);
begin
  if i.got_at is not null then raise exception 'not_found'; end if;
  update shop_items set removed_at = now() where id = i.id;
end $$;

-- Undo of shop_remove (within a few minutes, if nobody added the same thing meanwhile).
create function public.shop_restore(p_item uuid) returns void
language plpgsql security definer set search_path = public as $$
declare i shop_items;
begin
  select * into i from shop_items where id = p_item for update;
  if not found then raise exception 'not_found'; end if;
  perform home_guard(i.group_id, 'home_shopping');
  if i.removed_at is null or i.removed_at < now() - interval '10 minutes'
    or exists (select 1 from shop_items where group_id = i.group_id and item_key = i.item_key and got_at is null and removed_at is null) then return; end if;
  update shop_items set removed_at = null where id = i.id;
end $$;

create function public.shop_got(p_item uuid, p_got boolean) returns void
language plpgsql security definer set search_path = public as $$
declare i shop_items := shop_item_guard(p_item); trip uuid;
begin
  if p_got = (i.got_at is not null) then return; end if;
  if p_got then
    select id into trip from shop_trips where group_id = i.group_id and user_id = auth.uid() and ended_at is null;
    update shop_items set got_at = now(), got_by = auth.uid(), trip_id = trip where id = i.id;
  else
    if exists (select 1 from shop_items where group_id = i.group_id and item_key = i.item_key and got_at is null and removed_at is null) then raise exception 'already_on_list'; end if;
    update shop_items set got_at = null, got_by = null, trip_id = null where id = i.id;
  end if;
end $$;

-- «هجيبها»: first one wins; the others' notification turns into "X is getting it", silently.
create function public.shop_claim(p_item uuid, p_on boolean) returns void
language plpgsql security definer set search_path = public as $$
declare i shop_items := shop_item_guard(p_item); m record; who text := my_name();
begin
  if i.got_at is not null then raise exception 'already_got'; end if;
  if p_on then
    if i.claimed_by = auth.uid() then return; end if;
    if i.claimed_by is not null then raise exception 'already_claimed'; end if;
    update shop_items set claimed_by = auth.uid() where id = i.id;
    if i.urgent_step > 0 then
      for m in select user_id from group_members where group_id = i.group_id and user_id is not null and removed_at is null and user_id <> auth.uid() loop
        perform home_notify(m.user_id, i.group_id, 'home_shopping', 'urgent', 'shop_answer', who || ' هيجيبها', who || ' is getting it',
          shop_public_name(i, true) || case when m.user_id = i.added_by then '' else ' · مش مطلوب منك حاجة' end,
          shop_public_name(i, false) || case when m.user_id = i.added_by then '' else ' · nothing for you to do' end,
          jsonb_build_object('route', 'home_shop', 'item_id', i.id, 'tag', 'item:' || i.id), case when m.user_id = i.added_by then 'activity' else 'quiet' end);
      end loop;
    end if;
  else
    if i.claimed_by is distinct from auth.uid() then raise exception 'forbidden'; end if;
    update shop_items set claimed_by = null, urgent_step = case when urgent then 1 else urgent_step end, urgent_at = case when urgent then now() else urgent_at end where id = i.id;
    if i.urgent then insert into shop_declines values (i.id, auth.uid()) on conflict do nothing; perform shop_send_urgent(i.id); end if;
  end if;
end $$;

-- «مش هقدر». Once everybody declined, whoever asked is told right away.
create function public.shop_decline(p_item uuid) returns void
language plpgsql security definer set search_path = public as $$
declare i shop_items := shop_item_guard(p_item);
begin
  if i.got_at is not null or i.claimed_by is not null or i.added_by is not distinct from auth.uid() then return; end if;
  insert into shop_declines values (i.id, auth.uid()) on conflict do nothing;
  if i.urgent_step in (1, 2) and not exists (select 1 from group_members m where m.group_id = i.group_id and m.user_id is not null and m.removed_at is null
      and m.user_id is distinct from i.added_by and not exists (select 1 from shop_declines d where d.item_id = i.id and d.user_id = m.user_id)) then
    perform shop_tell_nobody(i.id);
  end if;
end $$;

create function public.shop_tell_nobody(p_item uuid) returns void
language plpgsql security definer set search_path = public as $$
declare i shop_items;
begin
  update shop_items set urgent_step = 3 where id = p_item returning * into i;
  perform home_notify(i.added_by, i.group_id, 'home_shopping', 'urgent', 'shop_answer', 'لسه محدش هيجيبها', 'Nobody is getting it yet',
    shop_public_name(i, true) || ' · الأحسن تتصل بحد', shop_public_name(i, false) || ' · better to call someone',
    jsonb_build_object('route', 'home_shop', 'item_id', i.id, 'tag', 'item:' || i.id), 'urgent');
end $$;

-- Can't find it: buy p_with instead. p_ask = only propose it to whoever wanted the item.
create function public.shop_swap(p_item uuid, p_with jsonb, p_ask boolean) returns void
language plpgsql security definer set search_path = public as $$
declare i shop_items := shop_item_guard(p_item); who text := my_name();
begin
  if i.got_at is not null then raise exception 'already_got'; end if;
  if not text_allowed(p_with ->> 'ar') or not text_allowed(p_with ->> 'en') then raise exception 'name_not_allowed'; end if;
  if p_ask then
    perform home_notify(i.added_by, i.group_id, 'home_shopping', 'items', 'shop_ask', who || ' مش لاقي ' || shop_public_name(i, true), who || ' can''t find ' || shop_public_name(i, false),
      'ينفع ' || (p_with ->> 'ar') || '؟', 'Is ' || (p_with ->> 'en') || ' OK?',
      jsonb_build_object('route', 'home_shop', 'item_id', i.id, 'tag', 'item:' || i.id, 'with', p_with), 'urgent');
    return;
  end if;
  if exists (select 1 from shop_items where group_id = i.group_id and item_key = p_with ->> 'key' and got_at is null and removed_at is null) then raise exception 'already_on_list'; end if;
  update shop_items set item_key = p_with ->> 'key', name_ar = p_with ->> 'ar', name_en = p_with ->> 'en', place = p_with ->> 'place',
    qty = (p_with ->> 'qty')::numeric, unit = p_with ->> 'unit' where id = i.id;
end $$;

create function public.shop_save_custom(p_group uuid, p_name text, p_place text, p_photo text default null, p_key text default null) returns text
language plpgsql security definer set search_path = public as $$
declare v uuid; nm text := left(trim(regexp_replace(coalesce(p_name, ''), '\s+', ' ', 'g')), 40);
begin
  perform home_guard(p_group, 'home_shopping');
  if nm = '' then raise exception 'invalid_name'; end if;
  if not text_allowed(nm) then raise exception 'name_not_allowed'; end if;
  if p_key is null then
    if (select count(*) from shop_customs where group_id = p_group) >= 300 then raise exception 'saved_limit'; end if;
    insert into shop_customs as c (group_id, name, place, photo, photo_ver, created_by) values (p_group, nm, p_place, p_photo, case when p_photo is null then 0 else 1 end, auth.uid())
    on conflict (group_id, lower(name)) do update set place = excluded.place, photo = coalesce(excluded.photo, c.photo), photo_ver = c.photo_ver + case when excluded.photo is null then 0 else 1 end
    returning id into v;
  else
    update shop_customs c set name = nm, place = p_place, photo = coalesce(p_photo, c.photo), photo_ver = c.photo_ver + case when p_photo is null then 0 else 1 end
    where c.group_id = p_group and 'c:' || c.id = p_key returning id into v;
    if v is null then raise exception 'not_found'; end if;
  end if;
  return 'c:' || v;
end $$;

create function public.shop_learn_word(p_group uuid, p_phrase text, p_key text) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform home_guard(p_group, 'home_shopping');
  if not text_allowed(p_phrase) then raise exception 'name_not_allowed'; end if;
  if (select count(*) from shop_words where group_id = p_group) >= 500 then return; end if;
  insert into shop_words values (p_group, lower(trim(p_phrase)), p_key) on conflict (group_id, phrase) do update set item_key = excluded.item_key;
end $$;

-- ------------------------------------------------------------ going out
create function public.shop_start_trip(p_group uuid, p_places text[], p_minutes int default 0) returns uuid
language plpgsql security definer set search_path = public as $$
declare v uuid; m record; who text := my_name(); ar text; en text;
begin
  perform home_guard(p_group, 'home_shopping');
  if coalesce(cardinality(p_places), 0) = 0 or not p_places <@ array['grocery', 'veg', 'bakery', 'butcher', 'fish', 'attar', 'pharmacy', 'home'] or p_minutes not between 0 and 240 then raise exception 'invalid'; end if;
  insert into shop_trips as t (group_id, user_id, places, leaves_at) values (p_group, auth.uid(), p_places, now() + make_interval(mins => p_minutes))
  on conflict (group_id, user_id) where ended_at is null do update set places = excluded.places returning id into v;
  if (select created_at from shop_trips where id = v) < now() then return v; end if;  -- only changed the places: everyone already knows
  ar := case when p_minutes = 0 then 'ناقصك حاجة؟ ضيفها دلوقتي' else 'ناقصك حاجة؟ قدامك ' || p_minutes || ' دقيقة' end;
  en := case when p_minutes = 0 then 'Need anything? Add it now' else 'Need anything? You have ' || p_minutes || ' minutes' end;
  for m in select user_id from group_members where group_id = p_group and user_id is not null and removed_at is null and user_id <> auth.uid() loop
    perform home_notify(m.user_id, p_group, 'home_shopping', 'items', 'shop_trip', who || ' هيشتري طلبات البيت', who || ' is going shopping', ar, en,
      jsonb_build_object('route', 'home_shop', 'tag', 'trip:' || v, 'actions', 'add'), 'activity');
  end loop;
  return v;
end $$;

create function public.equal_splits(p_members uuid[], p_cents bigint) returns jsonb language sql immutable as $$
  select jsonb_agg(jsonb_build_object('member_id', m, 'share_cents', p_cents / cardinality(p_members) + case when o <= p_cents % cardinality(p_members) then 1 else 0 end))
  from unnest(p_members) with ordinality u(m, o)
$$;

-- Ends my trip. With an amount and p_split, it becomes a normal group expense shared by everyone.
create function public.shop_end_trip(p_trip uuid, p_cents bigint default null, p_split boolean default false) returns uuid
language plpgsql security definer set search_path = public as $$
declare t shop_trips; e uuid; members uuid[]; mine uuid;
begin
  select * into t from shop_trips where id = p_trip for update;
  if not found or t.user_id <> auth.uid() then raise exception 'forbidden'; end if;
  if t.ended_at is not null then return null; end if;
  perform home_guard(t.group_id, 'home_shopping');
  if p_split then
    select array_agg(id order by joined_at, id), (array_agg(id) filter (where user_id = auth.uid()))[1] into members, mine from group_members where group_id = t.group_id and removed_at is null;
    e := create_expense_multi(t.group_id, 'طلبات البيت', p_cents, jsonb_build_array(jsonb_build_object('member_id', mine, 'paid_cents', p_cents)), equal_splits(members, p_cents), cairo_today());
  end if;
  update shop_trips set ended_at = now() where id = t.id;
  return e;
end $$;

-- ------------------------------------------------------------ "are you sure home needs nothing?"
create function public.shop_answer_suggestion(p_group uuid, p_keys text[], p_have boolean) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform home_guard(p_group, 'home_shopping');
  update shop_suggestions set answer = case when p_have then 'have' else 'add' end where group_id = p_group and user_id = auth.uid() and answer is null;
  if p_have then
    insert into shop_pace as p (group_id, item_key, factor, not_before)
    select p_group, r.item_key, 1.25, cairo_today() + greatest(1, ceil(r.gap * 0.25))::int from shop_rhythm(p_group) r where r.item_key = any (p_keys) and r.gap is not null
    on conflict (group_id, item_key) do update set factor = least(p.factor * 1.25, 4), not_before = excluded.not_before;
  end if;
end $$;
