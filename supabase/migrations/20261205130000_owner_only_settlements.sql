-- Only the group owner can record a settlement (mark a debt as paid). Same signature, so existing grants stay.
create or replace function public.record_settlement(p_group uuid, p_from uuid, p_to uuid, p_amount_cents bigint) returns uuid
language plpgsql security definer set search_path = public as $$
declare v_id uuid;
begin
  if not public.is_group_owner(p_group) then raise exception 'forbidden'; end if;
  if p_amount_cents is null or p_amount_cents <= 0 then raise exception 'invalid_amount'; end if;
  if p_from = p_to then raise exception 'invalid_member'; end if;
  if (select count(*) from public.group_members where group_id = p_group and id in (p_from, p_to)) <> 2 then raise exception 'invalid_member'; end if;
  insert into public.settlements (group_id, from_member, to_member, amount_cents, created_by)
  values (p_group, p_from, p_to, p_amount_cents, auth.uid()) returning id into v_id;
  return v_id;
end $$;
