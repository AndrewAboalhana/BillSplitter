-- Lets the client know up front that a group is read-only (Pro lapsed) instead of failing on the first write.
create or replace function public.group_writable(p_group uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select public.is_group_member(p_group) and public.group_is_writable(p_group, auth.uid())
$$;
revoke all on function public.group_writable(uuid) from public, anon;
grant execute on function public.group_writable(uuid) to authenticated;
