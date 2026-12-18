-- One expense can be paid by several members, with different amounts.
-- expense_payers is the source of truth for "who paid"; expenses.paid_by stays as the main (largest) payer for display.
create table public.expense_payers (
  expense_id uuid not null references public.expenses (id) on delete cascade,
  member_id uuid not null references public.group_members (id) on delete restrict,
  paid_cents bigint not null check (paid_cents > 0),
  primary key (expense_id, member_id)
);
alter table public.expense_payers enable row level security;
create policy expense_payers_read on public.expense_payers for select to authenticated
  using (exists (select 1 from public.expenses e where e.id = expense_id and public.is_group_member(e.group_id)));
revoke all on public.expense_payers from anon, authenticated;
grant select on public.expense_payers to authenticated;

-- Existing expenses: the single payer paid everything.
insert into public.expense_payers (expense_id, member_id, paid_cents)
select id, paid_by, amount_cents from public.expenses;

-- p_payers: [{"member_id": "...", "paid_cents": 5000}, ...] must add up to p_amount_cents.
create function public.create_expense_multi(
  p_group uuid, p_title text, p_amount_cents bigint, p_payers jsonb, p_splits jsonb, p_date date default current_date
) returns uuid language plpgsql security definer set search_path = public as $$
declare v_id uuid; s jsonb; v_sum bigint := 0; v_n int := 0; v_main uuid; v_max bigint := -1; v_paid bigint; v_m uuid;
begin
  if p_payers is null or jsonb_typeof(p_payers) <> 'array' or jsonb_array_length(p_payers) = 0 then raise exception 'invalid_payer'; end if;
  for s in select * from jsonb_array_elements(p_payers) loop
    v_m := (s ->> 'member_id')::uuid; v_paid := (s ->> 'paid_cents')::bigint;
    if v_paid is null or v_paid <= 0 then raise exception 'invalid_payer'; end if;
    if not exists (select 1 from public.group_members where id = v_m and group_id = p_group) then raise exception 'invalid_payer'; end if;
    v_sum := v_sum + v_paid; v_n := v_n + 1;
    if v_paid > v_max then v_max := v_paid; v_main := v_m; end if;
  end loop;
  if (select count(distinct (e ->> 'member_id')) from jsonb_array_elements(p_payers) e) <> v_n then raise exception 'invalid_payer'; end if;
  if v_sum <> p_amount_cents then raise exception 'payers_mismatch'; end if;

  -- validates group membership, title, amount and splits, and inserts the expense + splits (with the main payer)
  v_id := public.create_expense(p_group, p_title, p_amount_cents, v_main, p_splits, p_date);
  delete from public.expense_payers where expense_id = v_id;
  insert into public.expense_payers (expense_id, member_id, paid_cents)
  select v_id, (e ->> 'member_id')::uuid, (e ->> 'paid_cents')::bigint from jsonb_array_elements(p_payers) e;
  return v_id;
end $$;

-- The single-payer RPC records its payer row too, so balances can rely on expense_payers alone.
create or replace function public.tg_expense_default_payer() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  insert into public.expense_payers (expense_id, member_id, paid_cents) values (new.id, new.paid_by, new.amount_cents);
  return new;
end $$;
create trigger expenses_default_payer after insert on public.expenses
  for each row execute function public.tg_expense_default_payer();

-- Balances: paid (from expense_payers) - owed + settlements.
drop function public.get_group_balances(uuid);
create function public.get_group_balances(p_group uuid)
returns table (member_id uuid, display_name text, is_ghost boolean, user_id uuid, balance_cents bigint, instapay_address text)
language plpgsql stable security definer set search_path = public as $$
begin
  if not public.is_group_member(p_group) then raise exception 'forbidden'; end if;
  return query
  select m.id,
         coalesce(p.display_name, m.ghost_name, 'Member'),
         m.user_id is null,
         m.user_id,
         (coalesce((select sum(x.paid_cents) from public.expense_payers x join public.expenses e on e.id = x.expense_id where x.member_id = m.id and e.group_id = p_group), 0)
       - coalesce((select sum(s.share_cents) from public.expense_splits s join public.expenses e on e.id = s.expense_id where s.member_id = m.id and e.group_id = p_group), 0)
       + coalesce((select sum(t.amount_cents) from public.settlements t where t.from_member = m.id), 0)
       - coalesce((select sum(t.amount_cents) from public.settlements t where t.to_member = m.id), 0))::bigint,
         p.instapay_address
  from public.group_members m
  left join public.profiles p on p.id = m.user_id
  where m.group_id = p_group
  order by m.joined_at;
end $$;

-- remove_member must also keep members who paid part of an expense.
create or replace function public.remove_member(p_group uuid, p_member uuid) returns void
language plpgsql security definer set search_path = public as $$
declare m public.group_members; v_name text; v_used boolean;
begin
  if not public.is_group_owner(p_group) then raise exception 'forbidden'; end if;
  select * into m from public.group_members where id = p_member and group_id = p_group;
  if not found then raise exception 'invalid_member'; end if;
  if m.user_id = auth.uid() then raise exception 'use_leave_group'; end if;
  select exists (
    select 1 from public.expenses where paid_by = p_member
    union all select 1 from public.expense_payers where member_id = p_member
    union all select 1 from public.expense_splits where member_id = p_member
    union all select 1 from public.settlements where from_member = p_member or to_member = p_member) into v_used;
  if v_used then
    select display_name into v_name from public.profiles where id = m.user_id;
    update public.group_members set ghost_name = coalesce(m.ghost_name, v_name, 'Member'), user_id = null, role = 'member' where id = p_member;
  else
    delete from public.group_members where id = p_member;
  end if;
end $$;

revoke execute on function public.create_expense_multi(uuid, text, bigint, jsonb, jsonb, date), public.get_group_balances(uuid),
  public.tg_expense_default_payer() from public, anon, authenticated;
grant execute on function public.create_expense_multi(uuid, text, bigint, jsonb, jsonb, date), public.get_group_balances(uuid) to authenticated;
