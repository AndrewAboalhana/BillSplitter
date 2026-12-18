-- Settlement due date (set by the group owner) and InstaPay address (set by each user on their own profile).

alter table public.groups add column settle_due_date date;
alter table public.profiles add column instapay_address text
  check (instapay_address is null or char_length(trim(instapay_address)) between 3 and 80);

-- Owner only. NULL clears the date. A past date is rejected so the reminder is never already overdue.
create function public.set_group_due_date(p_group uuid, p_date date) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.is_group_owner(p_group) then raise exception 'forbidden'; end if;
  if p_date is not null and p_date < current_date then raise exception 'invalid_date'; end if;
  update public.groups set settle_due_date = p_date where id = p_group;
end $$;

-- Own profile only. Empty string clears it. Shared with the user's group mates through profiles_read.
create function public.set_instapay_address(p_address text) returns void
language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is null then raise exception 'forbidden'; end if;
  update public.profiles
     set instapay_address = nullif(left(trim(coalesce(p_address, '')), 80), '')
   where id = auth.uid();
end $$;

-- Balances now also return each member's InstaPay address (NULL for name-only members).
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
         (coalesce((select sum(e.amount_cents) from public.expenses e where e.paid_by = m.id), 0)
       - coalesce((select sum(s.share_cents) from public.expense_splits s join public.expenses e on e.id = s.expense_id where s.member_id = m.id and e.group_id = p_group), 0)
       + coalesce((select sum(t.amount_cents) from public.settlements t where t.from_member = m.id), 0)
       - coalesce((select sum(t.amount_cents) from public.settlements t where t.to_member = m.id), 0))::bigint,
         p.instapay_address
  from public.group_members m
  left join public.profiles p on p.id = m.user_id
  where m.group_id = p_group
  order by m.joined_at;
end $$;

revoke execute on function public.set_group_due_date(uuid, date), public.set_instapay_address(text), public.get_group_balances(uuid)
  from public, anon, authenticated;
grant execute on function public.set_group_due_date(uuid, date), public.set_instapay_address(text), public.get_group_balances(uuid)
  to authenticated;
