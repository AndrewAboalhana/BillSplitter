-- 1) Only the group owner can add expenses (all expense RPCs insert into public.expenses → one guard here).
create or replace function public.tg_expense_owner_only() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is not null and not public.is_group_owner(new.group_id) then raise exception 'forbidden'; end if;
  return new;
end $$;
drop trigger if exists expense_owner_only on public.expenses;
create trigger expense_owner_only before insert on public.expenses for each row execute function public.tg_expense_owner_only();

-- 2) remove_member tells the app what happened: 'deleted', or 'kept_as_name' when the member has history
--    (expenses, splits, settlements) that the balances still need.
drop function if exists public.remove_member(uuid, uuid);
create function public.remove_member(p_group uuid, p_member uuid) returns text
language plpgsql security definer set search_path = public as $$
declare m public.group_members; v_name text; v_used boolean;
begin
  if not public.is_group_owner(p_group) then raise exception 'forbidden'; end if;
  select * into m from public.group_members where id = p_member and group_id = p_group;
  if not found then raise exception 'invalid_member'; end if;
  if m.user_id = auth.uid() then raise exception 'use_leave_group'; end if;
  select exists (
    select 1 from public.expenses where paid_by = p_member
    union all select 1 from public.expense_splits where member_id = p_member
    union all select 1 from public.expense_payers where member_id = p_member
    union all select 1 from public.settlements where from_member = p_member or to_member = p_member) into v_used;
  if v_used then
    select display_name into v_name from public.profiles where id = m.user_id;
    update public.group_members set ghost_name = coalesce(m.ghost_name, v_name, 'Member'), user_id = null, role = 'member' where id = p_member;
    return 'kept_as_name';
  end if;
  delete from public.group_members where id = p_member;
  return 'deleted';
end $$;
revoke execute on function public.remove_member(uuid, uuid) from public, anon;
grant execute on function public.remove_member(uuid, uuid) to authenticated;
