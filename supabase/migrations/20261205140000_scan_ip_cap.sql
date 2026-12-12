-- Guests can scan without an account (anonymous auth), so a second cap per network address limits
-- farming many anonymous accounts. Only a salted hash of the IP is stored. Shared carrier IPs in Egypt
-- are common, so the cap is deliberately generous. Real device attestation is in docs/BACKLOG.md.
create table public.scan_ip_usage (
  ip_hash text not null,
  day date not null,
  count int not null default 0 check (count >= 0),
  primary key (ip_hash, day)
);
alter table public.scan_ip_usage enable row level security;  -- no policies: service role only

-- Single place for the per-IP daily limit.
create function public.scan_ip_daily_limit() returns int language sql immutable as $$ select 25 $$;

create function public.consume_scan_quota_ip(p_ip_hash text) returns boolean
language plpgsql security definer set search_path = public as $$
declare v_count int;
begin
  insert into public.scan_ip_usage as u (ip_hash, day, count) values (p_ip_hash, public.scan_today(), 1)
  on conflict (ip_hash, day) do update set count = u.count + 1 where u.count < public.scan_ip_daily_limit()
  returning u.count into v_count;
  return v_count is not null;
end $$;

create function public.refund_scan_quota_ip(p_ip_hash text) returns void
language sql security definer set search_path = public as $$
  update public.scan_ip_usage set count = greatest(count - 1, 0) where ip_hash = p_ip_hash and day = public.scan_today();
$$;

revoke execute on function public.consume_scan_quota_ip(text), public.refund_scan_quota_ip(text) from public, anon, authenticated;
grant execute on function public.consume_scan_quota_ip(text), public.refund_scan_quota_ip(text) to service_role;
