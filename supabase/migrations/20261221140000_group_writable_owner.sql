-- Pro: whether a group is writable now depends on its OWNER's plan, not the caller's memberships
-- (joining is unlimited, so a free member can join many groups and write in all of them).
-- Writable = no owner left, or the owner is Pro, or it's among the owner's oldest owned groups within the free cap.
-- Created by Andrew Abo Alhana — AA
create or replace function public.group_is_writable(p_group uuid, p_uid uuid default auth.uid()) returns boolean
language sql stable security definer set search_path = public as $$
  with o as (select user_id from public.group_members where group_id = p_group and role = 'owner' and user_id is not null limit 1)
  select p_uid is null
      or not exists (select 1 from o)
      or public.is_pro((select user_id from o))
      or p_group in (
        select gm.group_id from public.group_members gm
        where gm.user_id = (select user_id from o) and gm.role = 'owner'
        order by gm.joined_at, gm.id limit public.max_groups_per_user())
$$;
