-- A banned account (profiles.banned, set from the admin dashboard) can't change anything in groups:
-- no new groups, joins, expenses, splits, payers, settlements, invites or edits. It can still read and leave.
-- Created by Andrew Abo Alhana — AA

create or replace function public.tg_block_banned() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  -- auth.uid() is null for service_role / admin maintenance → allowed.
  if auth.uid() is not null and public.is_banned(auth.uid()) then
    -- Leaving a group stays allowed.
    if not (tg_table_name = 'group_members' and tg_op = 'DELETE') then raise exception 'banned'; end if;
  end if;
  return case when tg_op = 'DELETE' then old else new end;
end $$;
revoke all on function public.tg_block_banned() from public, anon, authenticated;

do $$
declare t text;
begin
  foreach t in array array['groups','group_members','expenses','expense_splits','expense_payers','settlements','group_invites'] loop
    if to_regclass('public.' || t) is not null then
      execute format('drop trigger if exists zz_block_banned on public.%I', t);
      -- "aa_" prefix → fires before other BEFORE triggers so the error is "banned", not something else.
      execute format('drop trigger if exists aa_block_banned on public.%I', t);
      execute format('create trigger aa_block_banned before insert or update or delete on public.%I for each row execute function public.tg_block_banned()', t);
    end if;
  end loop;
end $$;
