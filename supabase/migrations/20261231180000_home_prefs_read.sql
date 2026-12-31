-- The switches as this person left them (no row = everything on).
-- Created by Andrew Abo Alhana — AA
create function public.get_home_prefs() returns jsonb language sql stable security definer set search_path = public as $$
  select jsonb_build_object('urgent', coalesce(p.urgent, true), 'items', coalesce(p.items, true), 'bills', coalesce(p.bills, true), 'suggest', coalesce(p.suggest, true))
  from (select 1) x left join home_prefs p on p.user_id = auth.uid()
$$;
revoke all on function public.get_home_prefs() from public, anon, authenticated;
grant execute on function public.get_home_prefs() to authenticated;
