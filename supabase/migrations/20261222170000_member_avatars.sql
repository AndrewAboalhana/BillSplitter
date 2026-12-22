-- Group members: return photo-only members too (no @username yet), so their picture shows in the group.
create or replace function public.group_member_usernames(p_group uuid) returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare me uuid := auth.uid();
begin
  if me is null or not is_group_member(p_group) then raise exception 'forbidden'; end if;
  return coalesce((select jsonb_agg(jsonb_build_object('user_id', p.id, 'username', p.username, 'avatar_ver', p.avatar_ver))
    from group_members m join profiles p on p.id = m.user_id
    where m.group_id = p_group and (p.username is not null or p.avatar_ver > 0) and not coalesce(p.banned, false)
      and not exists (select 1 from profile_blocks b where (b.blocker = me and b.blocked = p.id) or (b.blocker = p.id and b.blocked = me))), '[]');
end $$;
