-- In-app notifications feed (phase A1). Rows are written only by triggers / security-definer functions;
-- clients read their own rows (RLS) and mark them read through mark_notifications_read().
-- Text is stored in Arabic and English so the push sender (A4) never has to build it.
create table if not exists public.notifications (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references public.profiles (id) on delete cascade,
  group_id   uuid references public.groups (id) on delete cascade,
  kind       text not null check (kind in ('expense_added', 'settlement', 'due_soon', 'reminder')),
  title_ar   text not null,
  title_en   text not null,
  body_ar    text not null default '',
  body_en    text not null default '',
  data       jsonb not null default '{}'::jsonb,
  read_at    timestamptz,
  created_at timestamptz not null default now()
);
create index if not exists notifications_user_idx on public.notifications (user_id, created_at desc);
alter table public.notifications enable row level security;
drop policy if exists notifications_own on public.notifications;
create policy notifications_own on public.notifications for select to authenticated using (user_id = auth.uid());
grant select on public.notifications to authenticated;

create or replace function public.money_text(p_cents bigint) returns text language sql immutable
as $$ select to_char(p_cents / 100.0, 'FM999999990.00') $$;

-- New expense → every other real member of the group.
create or replace function public.tg_notify_expense() returns trigger
language plpgsql security definer set search_path = public as $$
declare gname text; actor text;
begin
  select name into gname from groups where id = new.group_id;
  select display_name into actor from profiles where id = new.created_by;
  actor := coalesce(actor, 'حد');
  insert into notifications (user_id, group_id, kind, title_ar, title_en, body_ar, body_en, data)
  select m.user_id, new.group_id, 'expense_added',
         actor || ' ضاف مصروف', actor || ' added an expense',
         new.title || ' · ' || money_text(new.amount_cents) || ' في ' || gname,
         new.title || ' · ' || money_text(new.amount_cents) || ' in ' || gname,
         jsonb_build_object('expense_id', new.id)
  from group_members m
  where m.group_id = new.group_id and m.user_id is not null and m.user_id is distinct from new.created_by;
  return new;
end $$;
drop trigger if exists notify_expense on public.expenses;
create trigger notify_expense after insert on public.expenses for each row execute function public.tg_notify_expense();

-- Settlement recorded → payer and receiver (not whoever recorded it).
create or replace function public.tg_notify_settlement() returns trigger
language plpgsql security definer set search_path = public as $$
declare gname text; from_name text; to_name text;
begin
  select name into gname from groups where id = new.group_id;
  select coalesce(p.display_name, m.ghost_name) into from_name from group_members m left join profiles p on p.id = m.user_id where m.id = new.from_member;
  select coalesce(p.display_name, m.ghost_name) into to_name from group_members m left join profiles p on p.id = m.user_id where m.id = new.to_member;
  insert into notifications (user_id, group_id, kind, title_ar, title_en, body_ar, body_en, data)
  select m.user_id, new.group_id, 'settlement',
         from_name || ' دفع لـ' || to_name, from_name || ' paid ' || to_name,
         money_text(new.amount_cents) || ' · ' || gname, money_text(new.amount_cents) || ' · ' || gname,
         jsonb_build_object('settlement_id', new.id)
  from group_members m
  where m.id in (new.from_member, new.to_member) and m.user_id is not null and m.user_id is distinct from new.created_by;
  return new;
end $$;
drop trigger if exists notify_settlement on public.settlements;
create trigger notify_settlement after insert on public.settlements for each row execute function public.tg_notify_settlement();

-- Daily: settlement due in 2 days → every real member, once per group per day.
create or replace function public.notify_due_soon() returns int
language plpgsql security definer set search_path = public as $$
declare n int;
begin
  insert into notifications (user_id, group_id, kind, title_ar, title_en, body_ar, body_en)
  select m.user_id, g.id, 'due_soon', 'ميعاد التسوية بعد يومين', 'Settle-up is in 2 days', g.name, g.name
  from groups g join group_members m on m.group_id = g.id and m.user_id is not null
  where g.settle_due_date = current_date + 2
    and not exists (select 1 from notifications x where x.group_id = g.id and x.user_id = m.user_id
                    and x.kind = 'due_soon' and x.created_at::date = current_date);
  get diagnostics n = row_count;
  return n;
end $$;

-- Mark read: given ids, or all of mine when null.
create or replace function public.mark_notifications_read(p_ids uuid[] default null) returns int
language plpgsql security definer set search_path = public as $$
declare n int;
begin
  if auth.uid() is null then raise exception 'unauthorized'; end if;
  update notifications set read_at = now()
   where user_id = auth.uid() and read_at is null and (p_ids is null or id = any (p_ids));
  get diagnostics n = row_count;
  return n;
end $$;

revoke execute on function public.notify_due_soon(), public.mark_notifications_read(uuid[]) from public, anon;
grant execute on function public.mark_notifications_read(uuid[]) to authenticated;

-- Schedule the daily job where pg_cron exists (Supabase: enable "pg_cron" in Database → Extensions). 09:00 Cairo = 07:00 UTC.
do $$ begin
  if exists (select 1 from pg_available_extensions where name = 'pg_cron') then
    create extension if not exists pg_cron;
    perform cron.schedule('notify-due-soon', '0 7 * * *', 'select public.notify_due_soon()');
  end if;
end $$;
