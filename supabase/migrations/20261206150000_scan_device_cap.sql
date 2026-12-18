-- Scans are limited per DEVICE (random install id) and per IP, not only per account, so extra or anonymous
-- accounts do not multiply the daily limit. The raw device id is never stored (sha256 only).
-- Real attestation (Play Integrity / App Attest) is still in docs/BACKLOG.md: a reinstall gets a new id.
create or replace function public.scan_daily_limit() returns int language sql immutable as $$ select 3 $$;
create or replace function public.scan_ip_daily_limit() returns int language sql immutable as $$ select 10 $$;
create function public.scan_device_daily_limit() returns int language sql immutable as $$ select 3 $$;

create table public.scan_device_usage (
  device_hash bytea not null,
  day date not null,
  count int not null default 0 check (count >= 0),
  primary key (device_hash, day)
);
alter table public.scan_device_usage enable row level security;  -- no policies: service role / definer only

create function public.consume_scan_quota_device(p_device text) returns table (allowed boolean, used int)
language plpgsql security definer set search_path = public, extensions as $$
declare v_count int; v_h bytea := digest(p_device, 'sha256');
begin
  insert into public.scan_device_usage as u (device_hash, day, count) values (v_h, public.scan_today(), 1)
  on conflict (device_hash, day) do update set count = u.count + 1 where u.count < public.scan_device_daily_limit()
  returning u.count into v_count;
  if v_count is null then
    select u.count into v_count from public.scan_device_usage u where u.device_hash = v_h and u.day = public.scan_today();
    return query select false, coalesce(v_count, public.scan_device_daily_limit());
  end if;
  return query select true, v_count;
end $$;

create function public.refund_scan_quota_device(p_device text) returns void
language sql security definer set search_path = public, extensions as $$
  update public.scan_device_usage set count = greatest(count - 1, 0)
  where device_hash = digest(p_device, 'sha256') and day = public.scan_today();
$$;

revoke execute on function public.consume_scan_quota_device(text), public.refund_scan_quota_device(text) from public, anon, authenticated;
grant execute on function public.consume_scan_quota_device(text), public.refund_scan_quota_device(text) to service_role;

-- What the app shows: the tighter of the account and the device.
drop function public.get_scan_quota();
create function public.get_scan_quota(p_device text default null)
returns table (used int, daily_limit int, remaining int, resets_at timestamptz)
language sql stable security definer set search_path = public, extensions as $$
  select greatest(coalesce(su.count, 0), coalesce(d.count, 0)), public.scan_daily_limit(),
         greatest(public.scan_daily_limit() - greatest(coalesce(su.count, 0), coalesce(d.count, 0)), 0), public.scan_resets_at()
  from (select 1) x
  left join public.scan_usage su on su.user_id = auth.uid() and su.day = public.scan_today()
  left join public.scan_device_usage d on p_device is not null and d.device_hash = digest(p_device, 'sha256') and d.day = public.scan_today()
  where auth.uid() is not null;
$$;
revoke execute on function public.get_scan_quota(text) from public, anon;
grant execute on function public.get_scan_quota(text) to authenticated;
