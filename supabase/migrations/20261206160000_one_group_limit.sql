-- Free plan: a user can be in ONE group (created or joined, no difference).
-- The limit lives in ONE place: max_groups_per_user(). Pro will raise it later (feat/pro).
create or replace function public.max_groups_per_user() returns int
language sql immutable as $$ select 1 $$;

create or replace function public.my_group_count(p_uid uuid) returns int
language sql stable security definer set search_path = public as $$
  select count(*)::int from public.group_members where user_id = p_uid
$$;
revoke all on function public.my_group_count(uuid) from public, anon, authenticated;

create or replace function public.create_group(p_name text) returns uuid
language plpgsql security definer set search_path = public as $$
declare v_uid uuid := auth.uid(); v_id uuid;
begin
  if v_uid is null then raise exception 'not_authenticated'; end if;
  if char_length(trim(coalesce(p_name, ''))) not between 1 and 60 then raise exception 'invalid_name'; end if;
  perform pg_advisory_xact_lock(hashtext(v_uid::text));
  if public.my_group_count(v_uid) >= public.max_groups_per_user() then raise exception 'group_limit'; end if;
  insert into public.groups (name, created_by) values (trim(p_name), v_uid) returning id into v_id;
  insert into public.group_members (group_id, user_id, role) values (v_id, v_uid, 'owner');
  return v_id;
end $$;

create or replace function public.join_group(p_code text) returns jsonb
language plpgsql security definer set search_path = public, extensions as $$
declare
  v_uid uuid := auth.uid(); v_code text; inv public.group_invites; v_ghost public.group_members;
begin
  if v_uid is null then raise exception 'not_authenticated'; end if;
  if (select count(*) from public.join_attempts where user_id = v_uid and created_at > now() - interval '10 minutes') >= 10 then
    return jsonb_build_object('ok', false, 'error', 'too_many_attempts');
  end if;
  v_code := upper(regexp_replace(coalesce(p_code, ''), '[^A-Za-z0-9]', '', 'g'));
  select * into inv from public.group_invites where code_hash = digest(v_code, 'sha256') for update;
  if not found or inv.revoked or inv.expires_at < now() or inv.uses >= inv.max_uses then
    insert into public.join_attempts (user_id) values (v_uid);
    return jsonb_build_object('ok', false, 'error', 'invalid_invite');
  end if;
  if public.is_group_member(inv.group_id) then
    return jsonb_build_object('ok', true, 'group_id', inv.group_id, 'already_member', true);
  end if;
  perform pg_advisory_xact_lock(hashtext(v_uid::text));
  if public.my_group_count(v_uid) >= public.max_groups_per_user() then
    return jsonb_build_object('ok', false, 'error', 'group_limit');
  end if;
  if (select count(*) from public.group_members where group_id = inv.group_id) >= 30
     and inv.ghost_member_id is null then
    return jsonb_build_object('ok', false, 'error', 'member_limit');
  end if;

  select * into v_ghost from public.group_members
    where id = inv.ghost_member_id and group_id = inv.group_id and user_id is null for update;
  if found then
    update public.group_members set user_id = v_uid, ghost_name = null where id = v_ghost.id;
  else
    insert into public.group_members (group_id, user_id) values (inv.group_id, v_uid);
  end if;
  update public.group_invites set uses = uses + 1 where id = inv.id;
  return jsonb_build_object('ok', true, 'group_id', inv.group_id, 'already_member', false);
end $$;
