-- The owner can take name-only members out of a group too. Before, someone with any past expense came back as a name forever.
--   no history            → deleted
--   history, balance zero → 'removed': hidden from the member list, their name stays on old expenses
--   history, still owes   → name-only: refused (member_has_balance); an account member leaves but the name stays ('kept_as_name')
-- If a later change (deleted expense) gives a removed member a balance again, the app shows them again.
-- Created by Andrew Abo Alhana — AA
alter table public.group_members add column if not exists removed_at timestamptz;

create or replace function public.remove_member(p_group uuid, p_member uuid) returns text
language plpgsql security definer set search_path = public as $$
declare m public.group_members; v_name text; v_used boolean; v_balance bigint;
begin
  if not public.is_group_owner(p_group) then raise exception 'forbidden'; end if;
  select * into m from public.group_members where id = p_member and group_id = p_group for update;
  if not found then raise exception 'invalid_member'; end if;
  if m.user_id = auth.uid() then raise exception 'use_leave_group'; end if;
  select exists (
    select 1 from public.expenses where paid_by = p_member
    union all select 1 from public.expense_splits where member_id = p_member
    union all select 1 from public.expense_payers where member_id = p_member
    union all select 1 from public.settlements where from_member = p_member or to_member = p_member) into v_used;
  select balance_cents into v_balance from public.get_group_balances(p_group) where member_id = p_member;
  if v_used and v_balance <> 0 and m.user_id is null then raise exception 'member_has_balance'; end if;
  -- A "you are Mina" link must not work once Mina is out.
  delete from public.group_invites where ghost_member_id = p_member;
  if not v_used then
    delete from public.group_members where id = p_member;
    return 'deleted';
  end if;
  select display_name into v_name from public.profiles where id = m.user_id;
  update public.group_members set ghost_name = coalesce(m.ghost_name, v_name, 'Member'), user_id = null, role = 'member',
         removed_at = case when v_balance = 0 then now() end where id = p_member;
  return case when v_balance = 0 then 'removed' else 'kept_as_name' end;
end $$;
revoke execute on function public.remove_member(uuid, uuid) from public, anon;
grant execute on function public.remove_member(uuid, uuid) to authenticated;
