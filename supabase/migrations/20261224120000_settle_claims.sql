-- "Settle up" across all groups: the payer says "I paid", the receiver confirms, and only then the balance changes.
-- settlement_claims holds what is waiting for an answer; a confirmed claim becomes a normal settlement.
-- The owner-only record_settlement stays as it is. Name-only members can't answer: paying one is recorded at once and
-- the group owner is told. Created by Andrew Abo Alhana — AA

create table if not exists public.settlement_claims (
  id           uuid primary key default gen_random_uuid(),
  group_id     uuid not null references public.groups (id) on delete cascade,
  from_member  uuid not null references public.group_members (id) on delete cascade,
  to_member    uuid not null references public.group_members (id) on delete cascade,
  amount_cents bigint not null check (amount_cents > 0),
  status       text not null default 'pending' check (status in ('pending', 'confirmed', 'rejected', 'cancelled')),
  notified_on  date not null default current_date,
  created_at   timestamptz not null default now(),
  resolved_at  timestamptz,
  check (from_member <> to_member)
);
create unique index if not exists settlement_claims_one_pending on public.settlement_claims (group_id, from_member, to_member) where status = 'pending';
create index if not exists settlement_claims_group_idx on public.settlement_claims (group_id) where status = 'pending';
alter table public.settlement_claims enable row level security; -- no policies: only the functions below
revoke all on public.settlement_claims from anon, authenticated;

drop trigger if exists aa_block_banned on public.settlement_claims;
create trigger aa_block_banned before insert or update on public.settlement_claims for each row execute function public.tg_block_banned();
drop trigger if exists claims_writable on public.settlement_claims;
create trigger claims_writable before insert on public.settlement_claims for each row execute function public.tg_group_writable();

alter table public.notifications drop constraint if exists notifications_kind_check;
alter table public.notifications add constraint notifications_kind_check
  check (kind in ('expense_added', 'settlement', 'due_soon', 'reminder', 'announcement', 'payment_claim', 'payment_rejected'));

-- Everything the screen needs in one call: my groups, every member's balance (the app works out who pays whom),
-- pending claims, and who I already reminded today.
create or replace function public.settle_overview() returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare me uuid := auth.uid();
begin
  if me is null then raise exception 'unauthorized'; end if;
  return coalesce((
    select jsonb_agg(jsonb_build_object(
      'id', g.id, 'name', g.name, 'icon', g.icon, 'currency', g.currency, 'i_own', mine.role = 'owner',
      'writable', group_is_writable(g.id),
      'members', (select jsonb_agg(jsonb_build_object(
          'id', b.member_id, 'name', b.display_name, 'is_ghost', b.is_ghost, 'is_me', b.user_id is not distinct from me,
          'user_id', b.user_id, 'balance_cents', b.balance_cents, 'instapay', b.instapay_address,
          'avatar_ver', case when p.id is null or coalesce(p.banned, false)
              or exists (select 1 from profile_blocks x where (x.blocker = me and x.blocked = p.id) or (x.blocker = p.id and x.blocked = me))
            then 0 else p.avatar_ver end,
          'reminded', exists (select 1 from notifications n where n.user_id = b.user_id and n.group_id = g.id and n.kind = 'reminder'
              and n.data ->> 'from_user' = me::text and n.created_at::date = current_date)) order by b.ord)
        from get_group_balances(g.id) with ordinality b(member_id, display_name, is_ghost, user_id, balance_cents, instapay_address, ord)
        left join profiles p on p.id = b.user_id),
      'claims', coalesce((select jsonb_agg(jsonb_build_object('id', c.id, 'from', c.from_member, 'to', c.to_member,
          'amount_cents', c.amount_cents, 'can_nudge', c.notified_on < current_date) order by c.created_at)
        from settlement_claims c where c.group_id = g.id and c.status = 'pending'), '[]'::jsonb)
    ) order by g.created_at desc)
    from groups g join group_members mine on mine.group_id = g.id and mine.user_id = me), '[]'::jsonb);
end $$;

-- "I paid": waits for the receiver ('pending'), or is recorded at once when the receiver has no account ('recorded').
create or replace function public.claim_payment(p_group uuid, p_to uuid, p_amount_cents bigint) returns text
language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); v_from uuid; v_from_bal bigint; v_to group_members; v_to_bal bigint; gname text; my_name text; v_id uuid;
begin
  if me is null or not is_group_member(p_group) then raise exception 'forbidden'; end if;
  if p_amount_cents is null or p_amount_cents <= 0 then raise exception 'invalid_amount'; end if;
  perform pg_advisory_xact_lock(hashtext('settle:' || p_group::text));
  select member_id, balance_cents into v_from, v_from_bal from get_group_balances(p_group) where user_id = me;
  select * into v_to from group_members where id = p_to and group_id = p_group;
  if v_to.id is null or v_to.id = v_from then raise exception 'invalid_member'; end if;
  if exists (select 1 from settlement_claims where group_id = p_group and from_member = v_from and to_member = p_to and status = 'pending') then
    return 'pending'; -- double tap / second phone
  end if;
  select balance_cents into v_to_bal from get_group_balances(p_group) where member_id = p_to;
  -- Never more than I still owe or they are still owed (claims already waiting count as paid).
  v_from_bal := v_from_bal + coalesce((select sum(amount_cents) from settlement_claims where group_id = p_group and from_member = v_from and status = 'pending'), 0);
  v_to_bal := v_to_bal - coalesce((select sum(amount_cents) from settlement_claims where group_id = p_group and to_member = p_to and status = 'pending'), 0);
  if p_amount_cents > -v_from_bal or p_amount_cents > v_to_bal then raise exception 'balance_changed'; end if;

  if v_to.user_id is null then
    insert into settlements (group_id, from_member, to_member, amount_cents, created_by) values (p_group, v_from, p_to, p_amount_cents, me);
    return 'recorded';
  end if;
  insert into settlement_claims (group_id, from_member, to_member, amount_cents) values (p_group, v_from, p_to, p_amount_cents) returning id into v_id;
  select name into gname from groups where id = p_group;
  select display_name into my_name from profiles where id = me;
  insert into notifications (user_id, group_id, kind, title_ar, title_en, body_ar, body_en, data)
  values (v_to.user_id, p_group, 'payment_claim', 'دفعة من ' || my_name, 'Payment from ' || my_name,
          money_text(p_amount_cents) || ' في ' || gname || '. وصلتك؟', money_text(p_amount_cents) || ' in ' || gname || '. Did you get it?',
          jsonb_build_object('route', 'settle', 'claim_id', v_id));
  return 'pending';
end $$;

-- The receiver answers. The owner answers for a receiver who has left the app since.
create or replace function public.respond_claim(p_claim uuid, p_received boolean) returns void
language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); c settlement_claims; v_to uuid; v_from uuid; gname text; to_name text;
begin
  if me is null or p_received is null then raise exception 'forbidden'; end if;
  select * into c from settlement_claims where id = p_claim for update;
  if c.id is null then raise exception 'not_found'; end if;
  select user_id into v_to from group_members where id = c.to_member;
  if not (v_to is not distinct from me or (v_to is null and is_group_owner(c.group_id))) then raise exception 'forbidden'; end if;
  if c.status <> 'pending' then return; end if; -- already answered (double tap, other phone)
  update settlement_claims set status = case when p_received then 'confirmed' else 'rejected' end, resolved_at = now() where id = c.id;
  if p_received then
    insert into settlements (group_id, from_member, to_member, amount_cents, created_by) values (c.group_id, c.from_member, c.to_member, c.amount_cents, me);
    return; -- the settlement trigger tells the payer
  end if;
  select user_id into v_from from group_members where id = c.from_member;
  if v_from is null then return; end if;
  select name into gname from groups where id = c.group_id;
  select coalesce(p.display_name, m.ghost_name, '') into to_name from group_members m left join profiles p on p.id = m.user_id where m.id = c.to_member;
  insert into notifications (user_id, group_id, kind, title_ar, title_en, body_ar, body_en, data)
  values (v_from, c.group_id, 'payment_rejected', 'الدفعة لسه موصلتش لـ' || to_name, to_name || ' hasn''t received it yet',
          money_text(c.amount_cents) || ' · ' || gname, money_text(c.amount_cents) || ' · ' || gname,
          jsonb_build_object('route', 'settle', 'claim_id', c.id));
end $$;

-- The payer takes back a claim sent by mistake.
create or replace function public.cancel_claim(p_claim uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  update settlement_claims c set status = 'cancelled', resolved_at = now()
   where c.id = p_claim and c.status = 'pending'
     and exists (select 1 from group_members m where m.id = c.from_member and m.user_id = auth.uid());
end $$;

-- Ask the receiver again, once a day. true = sent.
create or replace function public.nudge_claim(p_claim uuid) returns boolean
language plpgsql security definer set search_path = public as $$
declare c settlement_claims; v_to uuid; gname text; my_name text;
begin
  select * into c from settlement_claims where id = p_claim and status = 'pending' for update;
  if c.id is null or not exists (select 1 from group_members m where m.id = c.from_member and m.user_id = auth.uid()) then raise exception 'not_found'; end if;
  select user_id into v_to from group_members where id = c.to_member;
  if c.notified_on >= current_date or v_to is null then return false; end if;
  update settlement_claims set notified_on = current_date where id = c.id;
  select name into gname from groups where id = c.group_id;
  select display_name into my_name from profiles where id = auth.uid();
  insert into notifications (user_id, group_id, kind, title_ar, title_en, body_ar, body_en, data)
  values (v_to, c.group_id, 'payment_claim', 'دفعة من ' || my_name, 'Payment from ' || my_name,
          money_text(c.amount_cents) || ' في ' || gname || '. وصلتك؟', money_text(c.amount_cents) || ' in ' || gname || '. Did you get it?',
          jsonb_build_object('route', 'settle', 'claim_id', c.id));
  return true;
end $$;

-- "Got it" without waiting for the payer to say so. Only the person who is owed can call it.
create or replace function public.mark_received(p_group uuid, p_from uuid, p_amount_cents bigint) returns void
language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); v_to uuid; v_to_bal bigint; v_from_bal bigint;
begin
  if me is null or not is_group_member(p_group) then raise exception 'forbidden'; end if;
  if p_amount_cents is null or p_amount_cents <= 0 then raise exception 'invalid_amount'; end if;
  perform pg_advisory_xact_lock(hashtext('settle:' || p_group::text));
  select member_id, balance_cents into v_to, v_to_bal from get_group_balances(p_group) where user_id = me;
  select balance_cents into v_from_bal from get_group_balances(p_group) where member_id = p_from;
  if v_from_bal is null or p_from = v_to then raise exception 'invalid_member'; end if;
  if p_amount_cents > v_to_bal or p_amount_cents > -v_from_bal then raise exception 'balance_changed'; end if;
  insert into settlements (group_id, from_member, to_member, amount_cents, created_by) values (p_group, p_from, v_to, p_amount_cents, me);
end $$;

-- A payment recorded any other way (owner, "Got it") answers the claim for the same two people, so it can't count twice.
create or replace function public.tg_close_claim() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  update settlement_claims set status = 'confirmed', resolved_at = now()
   where group_id = new.group_id and from_member = new.from_member and to_member = new.to_member and status = 'pending';
  return new;
end $$;
drop trigger if exists close_claim on public.settlements;
create trigger close_claim after insert on public.settlements for each row execute function public.tg_close_claim();

-- Settlement message: the payer reads "received" when the receiver confirmed it. When one side has no account and
-- someone other than the owner recorded it, the owner is told too.
create or replace function public.tg_notify_settlement() returns trigger
language plpgsql security definer set search_path = public as $$
declare gname text; from_name text; to_name text; to_user uuid; from_user uuid; by_receiver boolean;
begin
  select name into gname from groups where id = new.group_id;
  select coalesce(p.display_name, m.ghost_name), m.user_id into from_name, from_user from group_members m left join profiles p on p.id = m.user_id where m.id = new.from_member;
  select coalesce(p.display_name, m.ghost_name), m.user_id into to_name, to_user from group_members m left join profiles p on p.id = m.user_id where m.id = new.to_member;
  by_receiver := to_user is not null and to_user is not distinct from new.created_by;
  insert into notifications (user_id, group_id, kind, title_ar, title_en, body_ar, body_en, data)
  select m.user_id, new.group_id, 'settlement',
         case when by_receiver and m.id = new.from_member then 'تم تأكيد استلام ' || money_text(new.amount_cents) else from_name || ' دفع لـ' || to_name end,
         case when by_receiver and m.id = new.from_member then 'Payment of ' || money_text(new.amount_cents) || ' confirmed' else from_name || ' paid ' || to_name end,
         case when by_receiver and m.id = new.from_member then to_name || ' · ' || gname else money_text(new.amount_cents) || ' · ' || gname end,
         case when by_receiver and m.id = new.from_member then to_name || ' · ' || gname else money_text(new.amount_cents) || ' · ' || gname end,
         jsonb_build_object('settlement_id', new.id)
  from group_members m
  where m.group_id = new.group_id and m.user_id is not null and m.user_id is distinct from new.created_by
    and (m.id in (new.from_member, new.to_member) or (m.role = 'owner' and (from_user is null or to_user is null)));
  return new;
end $$;

-- Reminders open the settle-up screen.
create or replace function public.tg_reminder_route() returns trigger
language plpgsql as $$
begin
  if new.kind = 'reminder' and not (new.data ? 'route') then new.data := new.data || '{"route": "settle"}'::jsonb; end if;
  return new;
end $$;
drop trigger if exists reminder_route on public.notifications;
create trigger reminder_route before insert on public.notifications for each row execute function public.tg_reminder_route();

revoke execute on function public.settle_overview(), public.claim_payment(uuid, uuid, bigint), public.respond_claim(uuid, boolean),
  public.cancel_claim(uuid), public.nudge_claim(uuid), public.mark_received(uuid, uuid, bigint) from public, anon;
revoke execute on function public.tg_close_claim(), public.tg_reminder_route() from public, anon, authenticated;
grant execute on function public.settle_overview(), public.claim_payment(uuid, uuid, bigint), public.respond_claim(uuid, boolean),
  public.cancel_claim(uuid), public.nudge_claim(uuid), public.mark_received(uuid, uuid, bigint) to authenticated;
