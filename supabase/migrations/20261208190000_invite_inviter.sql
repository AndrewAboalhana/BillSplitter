-- B3: invite preview also returns who sent it ("كريم عازمك"). Same body as init + inviter_name.
create or replace function public.preview_invite(p_code text) returns jsonb
language plpgsql security definer set search_path = public, extensions as $$
declare
  v_uid uuid := auth.uid(); v_code text; inv public.group_invites; g public.groups; v_ghost text; v_count int; v_inviter text;
begin
  if v_uid is null then raise exception 'not_authenticated'; end if;
  if (select count(*) from public.join_attempts where user_id = v_uid and created_at > now() - interval '10 minutes') >= 10 then
    return jsonb_build_object('ok', false, 'error', 'too_many_attempts');
  end if;
  v_code := upper(regexp_replace(coalesce(p_code, ''), '[^A-Za-z0-9]', '', 'g'));
  select * into inv from public.group_invites where code_hash = digest(v_code, 'sha256');
  if not found or inv.revoked or inv.expires_at < now() or inv.uses >= inv.max_uses then
    insert into public.join_attempts (user_id) values (v_uid);
    return jsonb_build_object('ok', false, 'error', 'invalid_invite');
  end if;
  select * into g from public.groups where id = inv.group_id;
  select count(*) into v_count from public.group_members where group_id = g.id;
  select ghost_name into v_ghost from public.group_members where id = inv.ghost_member_id;
  select display_name into v_inviter from public.profiles where id = inv.created_by;
  return jsonb_build_object('ok', true, 'group_id', g.id, 'group_name', g.name, 'member_count', v_count,
                            'ghost_name', v_ghost, 'inviter_name', v_inviter, 'already_member', public.is_group_member(g.id));
end $$;
