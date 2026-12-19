-- Pro gets a higher daily scan limit. Free stays scan_daily_limit() (3). Both numbers live here, next to each other.
-- Pro is a paid account bound to a store purchase, so the per-device and per-IP anti-abuse caps do not apply to it.
create function public.scan_pro_daily_limit() returns int language sql immutable as $$ select 30 $$;

drop function public.consume_scan_quota(uuid);
create function public.consume_scan_quota(p_user uuid)
returns table (allowed boolean, used int, daily_limit int, resets_at timestamptz, pro boolean)
language plpgsql security definer set search_path = public as $$
declare v_count int; v_pro boolean := public.is_pro(p_user);
        v_limit int := case when public.is_pro(p_user) then public.scan_pro_daily_limit() else public.scan_daily_limit() end;
begin
  insert into public.scan_usage as su (user_id, day, count)
  values (p_user, public.scan_today(), 1)
  on conflict (user_id, day) do update set count = su.count + 1
    where su.count < v_limit
  returning su.count into v_count;

  if v_count is null then
    select su.count into v_count from public.scan_usage su where su.user_id = p_user and su.day = public.scan_today();
    return query select false, coalesce(v_count, v_limit), v_limit, public.scan_resets_at(), v_pro;
  else
    return query select true, v_count, v_limit, public.scan_resets_at(), v_pro;
  end if;
end $$;
revoke execute on function public.consume_scan_quota(uuid) from public, anon, authenticated;
grant execute on function public.consume_scan_quota(uuid) to service_role;

create or replace function public.get_scan_quota(p_device text default null)
returns table (used int, daily_limit int, remaining int, resets_at timestamptz)
language sql stable security definer set search_path = public, extensions as $$
  with c as (
    select public.is_pro() as pro,
           case when public.is_pro() then public.scan_pro_daily_limit() else public.scan_daily_limit() end as lim
  )
  select case when c.pro then coalesce(su.count, 0) else greatest(coalesce(su.count, 0), coalesce(d.count, 0)) end,
         c.lim,
         greatest(c.lim - case when c.pro then coalesce(su.count, 0) else greatest(coalesce(su.count, 0), coalesce(d.count, 0)) end, 0),
         public.scan_resets_at()
  from c
  left join public.scan_usage su on su.user_id = auth.uid() and su.day = public.scan_today()
  left join public.scan_device_usage d on p_device is not null and d.device_hash = digest(p_device, 'sha256') and d.day = public.scan_today()
  where auth.uid() is not null;
$$;
