-- Profile discovery: rate-limited exact @username lookup (search + links), and @usernames of group mates
-- so members can be tapped in a group.

create table if not exists public.profile_lookups (
  id bigint generated always as identity primary key,
  user_id uuid not null,
  at timestamptz not null default now()
);
create index if not exists profile_lookups_user_idx on public.profile_lookups (user_id, at desc);
alter table public.profile_lookups enable row level security;   -- RPC only

create or replace function public.get_public_profile(p_username text) returns jsonb
language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); p profiles; pro boolean; shared jsonb;
begin
  if me is null then raise exception 'not_authenticated'; end if;
  -- Anti-scraping: exact @username only, at most 30 lookups a minute per account.
  delete from profile_lookups where at < now() - interval '1 hour';
  if (select count(*) from profile_lookups where user_id = me and at > now() - interval '1 minute') >= 30 then
    raise exception 'rate_limited';
  end if;
  insert into profile_lookups (user_id) values (me);
  select * into p from profiles where username = lower(trim(p_username));
  if p.id is null or coalesce(p.banned, false)
     or exists (select 1 from profile_blocks where (blocker = me and blocked = p.id) or (blocker = p.id and blocked = me))
     or (p.is_private and p.id <> me and not shares_group_with(p.id)) then
    return jsonb_build_object('found', false);
  end if;
  pro := is_pro(p.id);
  select coalesce(jsonb_agg(jsonb_build_object('id', g.id, 'name', g.name, 'icon', g.icon,
           'members', (select count(*) from group_members x where x.group_id = g.id)) order by g.created_at desc), '[]')
    into shared from groups g
    where exists (select 1 from group_members a where a.group_id = g.id and a.user_id = me)
      and exists (select 1 from group_members b where b.group_id = g.id and b.user_id = p.id);
  return jsonb_build_object(
    'found', true, 'id', p.id, 'name', p.display_name, 'username', p.username, 'avatar_ver', p.avatar_ver,
    'pro', pro, 'title', case when pro then p.title_key end, 'accent', case when pro then p.accent end,
    'since', extract(year from p.created_at)::int, 'instapay', case when shares_group_with(p.id) then p.instapay_address end,
    'shared_groups', shared, 'is_me', p.id = me)
    || (profile_stats(p.id) - 'friends' - 'groups');
end $$;

create or replace function public.group_member_usernames(p_group uuid) returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare me uuid := auth.uid();
begin
  if me is null or not is_group_member(p_group) then raise exception 'forbidden'; end if;
  return coalesce((select jsonb_agg(jsonb_build_object('user_id', p.id, 'username', p.username, 'avatar_ver', p.avatar_ver))
    from group_members m join profiles p on p.id = m.user_id
    where m.group_id = p_group and p.username is not null and not coalesce(p.banned, false)
      and not exists (select 1 from profile_blocks b where (b.blocker = me and b.blocked = p.id) or (b.blocker = p.id and b.blocked = me))), '[]');
end $$;

revoke all on function public.group_member_usernames(uuid) from public, anon;
grant execute on function public.group_member_usernames(uuid) to authenticated;
