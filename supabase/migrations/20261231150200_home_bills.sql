-- «فواتير البيت»: who pays what, by when. One person, several where anyone may pay, or a share each.
-- The payment itself happens outside the app; this only records it. Money is integer cents.
-- Created by Andrew Abo Alhana — AA

create table public.home_bills (
  id          uuid primary key default gen_random_uuid(),
  group_id    uuid not null references public.groups (id) on delete cascade,
  kind        text not null check (kind ~ '^[a-z]{2,20}$'),   -- picture: elec, water, rent...
  name        text not null check (char_length(name) between 1 and 40),
  cents       bigint check (cents is null or cents between 1 and 100000000000),  -- null = not known yet
  due_on      date not null,
  anchor_day  int not null check (anchor_day between 1 and 31),  -- the 31st stays the 31st after February
  monthly     boolean not null default true,
  shared      boolean not null default false,   -- false: whoever pays closes it for all; true: a share each
  only_us     boolean not null default false,   -- seen only by its creator and the people on it
  auto_remind boolean not null default true,
  created_by  uuid references public.profiles (id) on delete set null,
  created_at  timestamptz not null default now(),
  claimed_by  uuid references public.group_members (id) on delete set null,
  cycle       int not null default 1,           -- goes up when fully paid: a second tap on an old screen can't pay the next month
  prev_cents  bigint,
  nudged_on   date,
  auto_on     date,
  late_count  int not null default 0,
  closed_at   timestamptz
);
create index home_bills_group on public.home_bills (group_id) where closed_at is null;
create index home_bills_due on public.home_bills (due_on) where closed_at is null;

create table public.home_bill_people (
  bill_id   uuid not null references public.home_bills (id) on delete cascade,
  member_id uuid not null references public.group_members (id) on delete cascade,
  primary key (bill_id, member_id)
);

create table public.home_bill_payments (
  bill_id    uuid not null references public.home_bills (id) on delete cascade,
  cycle      int not null,
  member_id  uuid not null references public.group_members (id) on delete cascade,
  cents      bigint not null check (cents > 0),
  expense_id uuid references public.expenses (id) on delete set null,
  recorded_by uuid references public.profiles (id) on delete set null,
  paid_at    timestamptz not null default now(),
  primary key (bill_id, cycle, member_id)
);

-- A reminder somebody asked to send later ("tonight" / "on the day").
create table public.home_bill_nudges (
  id      bigint generated always as identity primary key,
  bill_id uuid not null references public.home_bills (id) on delete cascade,
  cycle   int not null,
  by_user uuid not null references public.profiles (id) on delete cascade,
  polite  boolean not null default false,
  send_at timestamptz not null,
  sent    boolean not null default false
);

do $$ declare t text; begin
  foreach t in array array['home_bills', 'home_bill_people', 'home_bill_payments', 'home_bill_nudges'] loop
    execute format('alter table public.%I enable row level security', t);
    execute format('revoke all on public.%I from anon, authenticated', t);
  end loop;
end $$;

create function public.bill_visible(b public.home_bills, p_uid uuid default auth.uid()) returns boolean
language sql stable security definer set search_path = public as $$
  select not b.only_us or b.created_by is not distinct from p_uid
    or exists (select 1 from home_bill_people p join group_members m on m.id = p.member_id where p.bill_id = b.id and m.user_id = p_uid)
$$;

create function public.bill_guard(p_bill uuid) returns public.home_bills
language plpgsql security definer set search_path = public as $$
declare b home_bills;
begin
  select * into b from home_bills where id = p_bill for update;
  if not found or b.closed_at is not null then raise exception 'not_found'; end if;
  perform home_guard(b.group_id, 'home_bills');
  if not bill_visible(b) then raise exception 'not_found'; end if;
  return b;
end $$;

create function public.due_words(p_due date, p_ar boolean) returns text language sql stable as $$
  with d as (select p_due - (now() at time zone 'Africa/Cairo')::date as n)
  select case when p_ar then case when n < -1 then 'متأخرة ' || -n || case when -n between 3 and 10 then ' أيام' else ' يوم' end when n = -1 then 'كانت امبارح' when n = 0 then 'النهارده' when n = 1 then 'بكرة' when n = 2 then 'بعد يومين'
      else 'بعد ' || n || case when n between 3 and 10 then ' أيام' else ' يوم' end end
    else case when n < -1 then -n || ' days late' when n = -1 then 'was due yesterday' when n = 0 then 'due today' when n = 1 then 'due tomorrow' else 'due in ' || n || ' days' end end from d
$$;

-- To everyone who still has to pay (only the claimer, once somebody claimed it). Private bills say no amount.
create function public.bill_send(b public.home_bills, p_by uuid, p_polite boolean, p_auto boolean) returns int
language plpgsql security definer set search_path = public as $$
declare m record; n int := 0; many boolean; who text; amt text := case when b.cents is null or b.only_us then '' else ' · ' || money_text(b.cents) end;
begin
  select display_name into who from profiles where id = p_by;
  select count(*) > 1 into many from home_bill_people p where p.bill_id = b.id;
  for m in select gm.user_id from home_bill_people p join group_members gm on gm.id = p.member_id
      where p.bill_id = b.id and gm.user_id is not null and gm.removed_at is null and gm.user_id is distinct from p_by
        and (b.claimed_by is null or b.claimed_by = gm.id)
        and not exists (select 1 from home_bill_payments x where x.bill_id = b.id and x.cycle = b.cycle and x.member_id = gm.id) loop
    if home_notify(m.user_id, b.group_id, 'home_bills', 'bills', 'bill_due',
      b.name || ': ' || due_words(b.due_on, true), b.name || ': ' || due_words(b.due_on, false),
      coalesce('تذكير من ' || who, 'تذكير') || amt || case when p_polite then ' · شكراً مقدماً' when many and not b.shared and b.claimed_by is null then ' · أي حد فيكم يدفعها' else '' end,
      coalesce('Reminder from ' || who, 'Reminder') || amt || case when p_polite then ' · thank you' when many and not b.shared and b.claimed_by is null then ' · either of you can pay' else '' end,
      jsonb_build_object('route', 'home_bills', 'bill_id', b.id, 'cycle', b.cycle, 'tag', 'bill:' || b.id, 'actions', case when many and not b.shared and b.claimed_by is null then 'claim_bill,open' else 'open' end),
      'activity', p_auto) then n := n + 1; end if;
  end loop;
  return n;
end $$;

create function public.get_home_bills(p_group uuid) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform home_guard(p_group, 'home_bills', false);
  return jsonb_build_object(
    'on', home_ready(p_group), 'writable', group_is_writable(p_group), 'currency', (select currency from groups where id = p_group), 'today', cairo_today(),
    'bills', coalesce((select jsonb_agg(jsonb_build_object('id', b.id, 'kind', b.kind, 'name', b.name, 'cents', b.cents, 'due', b.due_on, 'monthly', b.monthly, 'shared', b.shared,
        'only_us', b.only_us, 'auto', b.auto_remind, 'by', b.created_by, 'claimed', b.claimed_by, 'cycle', b.cycle, 'prev_cents', b.prev_cents, 'nudged', b.nudged_on is not distinct from cairo_today(),
        'people', (select jsonb_agg(p.member_id order by m.joined_at, m.id) from home_bill_people p join group_members m on m.id = p.member_id where p.bill_id = b.id),
        'paid', coalesce((select jsonb_agg(jsonb_build_object('member', x.member_id, 'cents', x.cents)) from home_bill_payments x where x.bill_id = b.id and x.cycle = b.cycle), '[]')) order by b.due_on, b.created_at)
      from home_bills b where b.group_id = p_group and b.closed_at is null and bill_visible(b)), '[]'),
    'done', coalesce((select jsonb_agg(jsonb_build_object('kind', d.kind, 'name', d.name, 'cents', d.cents, 'by', d.by) order by d.at desc) from (
        select b.kind, b.name, sum(x.cents) as cents, jsonb_agg(x.member_id order by x.paid_at) as by, max(x.paid_at) as at
        from home_bill_payments x join home_bills b on b.id = x.bill_id
        where b.group_id = p_group and bill_visible(b) and x.paid_at >= (date_trunc('month', now() at time zone 'Africa/Cairo') at time zone 'Africa/Cairo')
          and (x.cycle < b.cycle or b.closed_at is not null) group by b.id, x.cycle) d), '[]'),
    'members', coalesce((select jsonb_agg(jsonb_build_object('id', m.id, 'user_id', m.user_id, 'name', coalesce(p.display_name, m.ghost_name), 'avatar_ver', coalesce(p.avatar_ver, 0), 'me', m.user_id is not distinct from auth.uid()) order by m.joined_at, m.id)
      from group_members m left join profiles p on p.id = m.user_id where m.group_id = p_group and m.removed_at is null), '[]'));
end $$;

-- p_bill: {id?, kind, name, cents?, due, monthly, shared, only_us, auto, people: [member ids]}
create function public.save_home_bill(p_group uuid, p_bill jsonb) returns uuid
language plpgsql security definer set search_path = public as $$
declare b home_bills; v uuid := (p_bill ->> 'id')::uuid; ppl uuid[]; nm text := left(trim(coalesce(p_bill ->> 'name', '')), 40); d date := (p_bill ->> 'due')::date; m record; who text := my_name();
begin
  perform home_guard(p_group, 'home_bills');
  if not home_ready(p_group) then raise exception 'not_home'; end if;
  select array_agg(distinct x::uuid) into ppl from jsonb_array_elements_text(p_bill -> 'people') x;
  if nm = '' then raise exception 'invalid_name'; end if;
  if not text_allowed(nm) then raise exception 'name_not_allowed'; end if;
  if coalesce(cardinality(ppl), 0) = 0 or (select count(*) from group_members where group_id = p_group and removed_at is null and id = any (ppl)) <> cardinality(ppl) then raise exception 'invalid_member'; end if;
  if d is null or d not between cairo_today() - 366 and cairo_today() + 1100 then raise exception 'invalid_date'; end if;
  if v is null then
    if (select count(*) from home_bills where group_id = p_group and closed_at is null) >= setting('bill_max') then raise exception 'bill_limit'; end if;
    insert into home_bills (group_id, kind, name, cents, due_on, anchor_day, monthly, shared, only_us, auto_remind, created_by)
    values (p_group, p_bill ->> 'kind', nm, (p_bill ->> 'cents')::bigint, d, extract(day from d), (p_bill ->> 'monthly')::boolean, (p_bill ->> 'shared')::boolean and cardinality(ppl) > 1,
      (p_bill ->> 'only_us')::boolean, (p_bill ->> 'auto')::boolean, auth.uid()) returning * into b;
  else
    b := bill_guard(v);
    if b.group_id <> p_group then raise exception 'forbidden'; end if;
    -- somebody already paid their share: the amount, the people and the way it is split are settled for this month
    if exists (select 1 from home_bill_payments where bill_id = v and cycle = b.cycle)
      and (b.cents is distinct from (p_bill ->> 'cents')::bigint or b.shared <> ((p_bill ->> 'shared')::boolean and cardinality(ppl) > 1)
        or (select array_agg(member_id order by member_id) from home_bill_people where bill_id = v) <> (select array_agg(x order by x) from unnest(ppl) x)) then raise exception 'part_paid'; end if;
    update home_bills set kind = p_bill ->> 'kind', name = nm, cents = (p_bill ->> 'cents')::bigint, due_on = d, anchor_day = case when d = due_on then anchor_day else extract(day from d) end,
      monthly = (p_bill ->> 'monthly')::boolean, shared = (p_bill ->> 'shared')::boolean and cardinality(ppl) > 1, only_us = (p_bill ->> 'only_us')::boolean, auto_remind = (p_bill ->> 'auto')::boolean,
      claimed_by = case when claimed_by = any (ppl) and not ((p_bill ->> 'shared')::boolean and cardinality(ppl) > 1) then claimed_by end,
      late_count = case when d = due_on then late_count else 0 end, auto_on = case when d = due_on then auto_on end
      where id = v returning * into b;
  end if;
  -- newly added people hear about it once
  for m in select gm.user_id from group_members gm where gm.id = any (ppl) and gm.user_id is not null and gm.user_id <> auth.uid()
      and not exists (select 1 from home_bill_people p where p.bill_id = b.id and p.member_id = gm.id) loop
    perform home_notify(m.user_id, p_group, 'home_bills', 'bills', 'bill_new', 'فاتورة عليك: ' || b.name, 'A bill for you: ' || b.name,
      due_words(b.due_on, true) || ' · ' || who, due_words(b.due_on, false) || ' · ' || who, jsonb_build_object('route', 'home_bills', 'bill_id', b.id, 'tag', 'bill:' || b.id), 'activity');
  end loop;
  delete from home_bill_people where bill_id = b.id and member_id <> all (ppl);
  insert into home_bill_people select b.id, x from unnest(ppl) x on conflict do nothing;
  return b.id;
end $$;

create function public.remove_home_bill(p_bill uuid, p_undo boolean default false) returns void
language plpgsql security definer set search_path = public as $$
declare b home_bills;
begin
  if p_undo then
    select * into b from home_bills where id = p_bill for update;
    if not found or b.closed_at is null or b.closed_at < now() - interval '10 minutes' then return; end if;
    perform home_guard(b.group_id, 'home_bills');
    if not bill_visible(b) then raise exception 'not_found'; end if;
    update home_bills set closed_at = null where id = p_bill;
  else
    b := bill_guard(p_bill);
    update home_bills set closed_at = now() where id = b.id;
  end if;
end $$;

create function public.bill_tell(b public.home_bills, p_ar text, p_en text, p_body_ar text, p_body_en text) returns void
language plpgsql security definer set search_path = public as $$
declare m record;
begin
  for m in select distinct u as user_id from (select b.created_by as u union select gm.user_id from home_bill_people p join group_members gm on gm.id = p.member_id where p.bill_id = b.id) x
      where u is not null and u <> auth.uid() and is_member_user(b.group_id, u) loop
    perform home_notify(m.user_id, b.group_id, 'home_bills', 'bills', 'bill_answer', p_ar, p_en, p_body_ar, p_body_en, jsonb_build_object('route', 'home_bills', 'bill_id', b.id, 'tag', 'bill:' || b.id), 'quiet');
  end loop;
end $$;

create function public.is_member_user(p_group uuid, p_uid uuid) returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from group_members where group_id = p_group and user_id = p_uid and removed_at is null)
$$;

-- «أنا هدفعها»: the others stop being reminded.
create function public.claim_home_bill(p_bill uuid, p_cycle int, p_on boolean) returns void
language plpgsql security definer set search_path = public as $$
declare b home_bills := bill_guard(p_bill); mine uuid;
begin
  if b.cycle <> p_cycle then raise exception 'already_paid'; end if;
  select p.member_id into mine from home_bill_people p join group_members m on m.id = p.member_id where p.bill_id = b.id and m.user_id = auth.uid();
  if mine is null or b.shared then raise exception 'forbidden'; end if;
  if p_on then
    if b.claimed_by = mine then return; end if;
    if b.claimed_by is not null then raise exception 'already_claimed'; end if;
    update home_bills set claimed_by = mine where id = b.id;
    perform bill_tell(b, my_name() || ' هيدفع ' || b.name, my_name() || ' is paying ' || b.name, 'مش مطلوب منك حاجة', 'Nothing for you to do');
  else
    if b.claimed_by is distinct from mine then return; end if;
    update home_bills set claimed_by = null where id = b.id;
    perform bill_tell(b, b.name || ' رجعت محتاجة حد يدفعها', b.name || ' needs someone to pay it again', due_words(b.due_on, true), due_words(b.due_on, false));
  end if;
end $$;

-- Records a payment by p_member (default: me). The row lock + p_cycle stop two people from recording the same bill.
-- p_split turns it into a group expense: between the people on it, or the whole home when it is on one person.
-- Returns {"closed": bool, "next_due": date|null}.
create function public.pay_home_bill(p_bill uuid, p_cycle int, p_cents bigint, p_split boolean default false, p_member uuid default null) returns jsonb
language plpgsql security definer set search_path = public as $$
declare b home_bills := bill_guard(p_bill); payer uuid := p_member; e uuid; ppl uuid[]; owed uuid[]; closed boolean; nxt date; m1 date; who text;
begin
  if b.cycle <> p_cycle then raise exception 'already_paid'; end if;
  if p_cents is null or p_cents not between 1 and 100000000000 then raise exception 'invalid_amount'; end if;
  if payer is null then select id into payer from group_members where group_id = b.group_id and user_id = auth.uid(); end if;
  select array_agg(member_id order by member_id) into ppl from home_bill_people where bill_id = b.id;
  if not exists (select 1 from group_members where id = payer and group_id = b.group_id and removed_at is null) then raise exception 'invalid_member'; end if;
  if b.shared and payer <> all (ppl) then raise exception 'invalid_member'; end if;
  if p_split then
    if b.shared then raise exception 'invalid'; end if;
    if b.only_us then raise exception 'private_bill'; end if;  -- an expense is seen by the whole group
    owed := case when cardinality(ppl) > 1 then ppl else (select array_agg(id order by joined_at, id) from group_members where group_id = b.group_id and removed_at is null) end;
    e := create_expense_multi(b.group_id, b.name, p_cents, jsonb_build_array(jsonb_build_object('member_id', payer, 'paid_cents', p_cents)), equal_splits(owed, p_cents), cairo_today());
  end if;
  begin
    insert into home_bill_payments (bill_id, cycle, member_id, cents, expense_id, recorded_by) values (b.id, b.cycle, payer, p_cents, e, auth.uid());
  exception when unique_violation then raise exception 'already_paid'; end;
  closed := not b.shared or not exists (select 1 from unnest(ppl) x where not exists (select 1 from home_bill_payments y where y.bill_id = b.id and y.cycle = b.cycle and y.member_id = x));
  select coalesce(p.display_name, m.ghost_name) into who from group_members m left join profiles p on p.id = m.user_id where m.id = payer;
  if closed then
    if b.monthly then
      m1 := (date_trunc('month', b.due_on) + interval '1 month')::date;
      nxt := least(m1 + b.anchor_day - 1, (m1 + interval '1 month' - interval '1 day')::date);
    end if;
    update home_bills set cycle = cycle + 1, claimed_by = null, auto_on = null, late_count = 0, nudged_on = null, due_on = coalesce(nxt, due_on), closed_at = case when monthly then null else now() end,
      prev_cents = (select sum(cents) from home_bill_payments where bill_id = b.id and cycle = b.cycle) where id = b.id;
  end if;
  if e is null then  -- a group expense already tells everyone
    perform bill_tell(b, b.name || case when closed then ' اتدفعت' else ': ' || who || ' دفع نصيبه' end, b.name || case when closed then ' is paid' else ': ' || who || ' paid a share' end,
      who, who);
  end if;
  return jsonb_build_object('closed', closed, 'next_due', nxt);
end $$;

-- «فكّره»: once a day per bill. p_when: now / evening / due_day.
create function public.nudge_home_bill(p_bill uuid, p_when text default 'now', p_polite boolean default false) returns void
language plpgsql security definer set search_path = public as $$
declare b home_bills := bill_guard(p_bill); at timestamptz;
begin
  if b.nudged_on is not distinct from cairo_today() then raise exception 'already_nudged'; end if;
  at := case p_when when 'now' then now()
    when 'evening' then greatest((cairo_today() + time '20:00') at time zone 'Africa/Cairo', now())
    when 'due_day' then greatest((b.due_on + make_time(setting('bill_hour')::int, 0, 0)) at time zone 'Africa/Cairo', now()) end;
  if at is null then raise exception 'invalid'; end if;
  update home_bills set nudged_on = cairo_today() where id = b.id;
  insert into home_bill_nudges (bill_id, cycle, by_user, polite, send_at, sent) values (b.id, b.cycle, auth.uid(), p_polite, at, at <= now());
  if at <= now() then perform bill_send(b, auth.uid(), p_polite, false); end if;
end $$;
