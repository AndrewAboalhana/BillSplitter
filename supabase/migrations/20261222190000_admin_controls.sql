-- Admin controls v2: runtime settings (scan limits, AI budget + prices, Gemini model, integrity mode),
-- integrity events + device blocks, per-user actions (revoke Pro, adjust scans, force logout), group lock.

-- 1. Runtime settings ------------------------------------------------------------------------------
create table if not exists public.admin_settings (
  key text primary key,
  value jsonb not null,
  updated_at timestamptz not null default now()
);
alter table public.admin_settings enable row level security;   -- RPC only

create or replace function public.setting_num(p_key text, p_default numeric) returns numeric
language sql stable security definer set search_path = public as $$
  select coalesce((select (value #>> '{}')::numeric from admin_settings where key = p_key), p_default)
$$;
create or replace function public.setting_text(p_key text, p_default text) returns text
language sql stable security definer set search_path = public as $$
  select coalesce((select value #>> '{}' from admin_settings where key = p_key), p_default)
$$;

-- The daily scan limits now read from settings (defaults unchanged: 3 free / 30 Pro). Still ONE place each.
create or replace function public.scan_daily_limit() returns int
language sql stable security definer set search_path = public as $$ select setting_num('scan_limit_free', 3)::int $$;
create or replace function public.scan_pro_daily_limit() returns int
language sql stable security definer set search_path = public as $$ select setting_num('scan_limit_pro', 30)::int $$;

-- USD spent on AI today (Cairo day), from logged tokens × the configured prices.
create or replace function public.ai_spend_today_usd() returns numeric
language sql stable security definer set search_path = public as $$
  select round((coalesce(sum(input_tokens), 0) * setting_num('price_in_per_m', 0.30)
              + coalesce(sum(output_tokens), 0) * setting_num('price_out_per_m', 2.50)) / 1000000.0, 4)
  from scan_events where at >= (date_trunc('day', now() at time zone 'Africa/Cairo') at time zone 'Africa/Cairo')
$$;

-- What scan-receipt needs on each call (service role).
create or replace function public.runtime_settings() returns jsonb
language sql stable security definer set search_path = public as $$
  select jsonb_build_object(
    'integrity_mode', setting_text('integrity_mode', ''),
    'gemini_model', setting_text('gemini_model', ''),
    'ai_daily_budget_usd', setting_num('ai_daily_budget_usd', 0),
    'ai_spend_today_usd', ai_spend_today_usd())
$$;

create or replace function public.admin_settings_get() returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform assert_admin();
  return jsonb_build_object(
    'scan_limit_free', setting_num('scan_limit_free', 3), 'scan_limit_pro', setting_num('scan_limit_pro', 30),
    'ai_daily_budget_usd', setting_num('ai_daily_budget_usd', 0),
    'price_in_per_m', setting_num('price_in_per_m', 0.30), 'price_out_per_m', setting_num('price_out_per_m', 2.50),
    'gemini_model', setting_text('gemini_model', ''), 'integrity_mode', setting_text('integrity_mode', ''),
    'ai_spend_today_usd', ai_spend_today_usd());
end $$;

create or replace function public.admin_settings_set(p_key text, p_value jsonb) returns void
language plpgsql security definer set search_path = public as $$
declare n numeric;
begin
  perform assert_admin();
  case p_key
    when 'scan_limit_free', 'scan_limit_pro' then
      n := (p_value #>> '{}')::numeric; if n is null or n < 0 or n > 500 then raise exception 'bad_value'; end if;
    when 'ai_daily_budget_usd', 'price_in_per_m', 'price_out_per_m' then
      n := (p_value #>> '{}')::numeric; if n is null or n < 0 or n > 10000 then raise exception 'bad_value'; end if;
    when 'gemini_model' then
      if (p_value #>> '{}') !~ '^[a-z0-9.\-]{0,60}$' then raise exception 'bad_value'; end if;
    when 'integrity_mode' then
      if (p_value #>> '{}') not in ('', 'off', 'log', 'enforce') then raise exception 'bad_value'; end if;
    else raise exception 'bad_key';
  end case;
  insert into admin_settings (key, value) values (p_key, p_value)
    on conflict (key) do update set value = excluded.value, updated_at = now();
  perform admin_log('setting', p_key, jsonb_build_object('value', p_value));
end $$;

-- 2. Integrity events + device blocks -------------------------------------------------------------
create table if not exists public.integrity_events (
  id bigint generated always as identity primary key,
  user_id uuid,
  device_hash bytea,
  platform text,
  reason text not null,
  blocked boolean not null default false,
  at timestamptz not null default now()
);
create index if not exists integrity_events_at_idx on public.integrity_events (at desc);
alter table public.integrity_events enable row level security;

create table if not exists public.device_blocks (
  device_hash bytea primary key,
  reason text not null default '',
  at timestamptz not null default now()
);
alter table public.device_blocks enable row level security;

create or replace function public.log_integrity_event(p_user uuid, p_device text, p_platform text, p_reason text, p_blocked boolean)
returns void language sql security definer set search_path = public, extensions as $$
  insert into integrity_events (user_id, device_hash, platform, reason, blocked)
  values (p_user, case when p_device is null then null else digest(p_device, 'sha256') end, left(p_platform, 10), left(p_reason, 60), p_blocked);
  delete from integrity_events where at < now() - interval '30 days';
$$;

create or replace function public.is_device_blocked(p_device text) returns boolean
language sql stable security definer set search_path = public, extensions as $$
  select exists (select 1 from device_blocks where device_hash = digest(p_device, 'sha256'))
$$;

create or replace function public.admin_integrity(p_days int default 7) returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare d int := least(greatest(p_days, 1), 30);
begin
  perform assert_admin();
  return jsonb_build_object(
    'mode', setting_text('integrity_mode', ''),
    'by_reason', (select coalesce(jsonb_agg(jsonb_build_object('reason', reason, 'platform', platform, 'n', n, 'blocked', b) order by n desc), '[]')
      from (select reason, platform, count(*) n, count(*) filter (where blocked) b from integrity_events
            where at >= now() - make_interval(days => d) group by reason, platform) x),
    'recent', (select coalesce(jsonb_agg(x), '[]') from (
      select i.at, i.platform, i.reason, i.blocked, encode(i.device_hash, 'hex') device, p.display_name name, i.user_id
      from integrity_events i left join profiles p on p.id = i.user_id order by i.at desc limit 50) x),
    'top_devices', (select coalesce(jsonb_agg(x), '[]') from (
      select encode(s.device_hash, 'hex') device, count(*) scans, count(*) filter (where s.error like 'limit_%') limited,
             count(distinct s.user_id) accounts, exists (select 1 from device_blocks b where b.device_hash = s.device_hash) blocked
      from scan_events s where s.device_hash is not null and s.at >= now() - make_interval(days => d)
      group by s.device_hash order by count(distinct s.user_id) desc, count(*) desc limit 20) x),
    'blocked', (select coalesce(jsonb_agg(jsonb_build_object('device', encode(device_hash, 'hex'), 'reason', reason, 'at', at) order by at desc), '[]') from device_blocks));
end $$;

create or replace function public.admin_block_device(p_device_hex text, p_block boolean, p_reason text default '') returns void
language plpgsql security definer set search_path = public as $$
begin
  perform assert_admin();
  if p_device_hex !~ '^[0-9a-f]{64}$' then raise exception 'bad_device'; end if;
  if p_block then
    insert into device_blocks (device_hash, reason) values (decode(p_device_hex, 'hex'), left(coalesce(p_reason, ''), 120)) on conflict do nothing;
  else
    delete from device_blocks where device_hash = decode(p_device_hex, 'hex');
  end if;
  perform admin_log(case when p_block then 'block_device' else 'unblock_device' end, p_device_hex, '{}');
end $$;

-- 3. Per-user actions -----------------------------------------------------------------------------
create or replace function public.admin_revoke_pro(p_user uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform assert_admin();
  update entitlements set status = 'revoked', expires_at = now(), updated_at = now() where user_id = p_user;
  perform admin_log('revoke_pro', p_user::text, '{}');
end $$;

-- Give back [p_scans] of today's scans (negative = use some up).
create or replace function public.admin_adjust_scans(p_user uuid, p_scans int) returns int
language plpgsql security definer set search_path = public as $$
declare v int;
begin
  perform assert_admin();
  if p_scans is null or abs(p_scans) > 100 then raise exception 'bad_value'; end if;
  insert into scan_usage as su (user_id, day, count) values (p_user, scan_today(), greatest(-p_scans, 0))
    on conflict (user_id, day) do update set count = greatest(su.count - p_scans, 0)
    returning count into v;
  perform admin_log('adjust_scans', p_user::text, jsonb_build_object('scans', p_scans));
  return v;
end $$;

-- Signs the user out everywhere (refresh tokens revoked; the access token dies within the hour).
create or replace function public.admin_force_logout(p_user uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform assert_admin();
  if to_regclass('auth.refresh_tokens') is not null then execute 'delete from auth.refresh_tokens where user_id = $1::text' using p_user; end if;
  if to_regclass('auth.sessions') is not null then execute 'delete from auth.sessions where user_id = $1' using p_user; end if;
  perform admin_log('force_logout', p_user::text, '{}');
end $$;

-- 4. Groups: detail + lock ------------------------------------------------------------------------
-- Locks live in their own table so (un)locking never goes through the groups write trigger.
create table if not exists public.group_locks (
  group_id uuid primary key references public.groups (id) on delete cascade,
  at timestamptz not null default now()
);
alter table public.group_locks enable row level security;

create or replace function public.group_is_writable(p_group uuid, p_uid uuid default auth.uid()) returns boolean
language sql stable security definer set search_path = public as $$
  with o as (select user_id from public.group_members where group_id = p_group and role = 'owner' and user_id is not null limit 1)
  select not exists (select 1 from public.group_locks where group_id = p_group) and (
      p_uid is null
      or not exists (select 1 from o)
      or public.is_pro((select user_id from o))
      or p_group in (
        select gm.group_id from public.group_members gm
        where gm.user_id = (select user_id from o) and gm.role = 'owner'
        order by gm.joined_at, gm.id limit public.max_groups_per_user()))
$$;

create or replace function public.admin_group(p_group uuid) returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform assert_admin();
  return (select jsonb_build_object(
    'id', g.id, 'name', g.name, 'currency', g.currency, 'locked', exists (select 1 from group_locks l where l.group_id = g.id), 'created_at', g.created_at,
    'members', (select coalesce(jsonb_agg(jsonb_build_object('id', m.id, 'user_id', m.user_id, 'name', coalesce(p.display_name, m.ghost_name),
                  'role', m.role, 'ghost', m.user_id is null, 'joined_at', m.joined_at) order by m.joined_at), '[]')
                from group_members m left join profiles p on p.id = m.user_id where m.group_id = g.id),
    'expenses', (select coalesce(jsonb_agg(x order by x.created_at desc), '[]') from (
                  select e.id, e.title, e.amount_cents, e.expense_date, e.created_at, coalesce(p.display_name, '') added_by
                  from expenses e left join profiles p on p.id = e.created_by where e.group_id = g.id
                  order by e.created_at desc limit 100) x),
    'settlements', (select count(*) from settlements s where s.group_id = g.id))
  from groups g where g.id = p_group);
end $$;

create or replace function public.admin_lock_group(p_group uuid, p_locked boolean) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform assert_admin();
  if p_locked then insert into group_locks (group_id) values (p_group) on conflict do nothing;
  else delete from group_locks where group_id = p_group; end if;
  perform admin_log(case when p_locked then 'lock_group' else 'unlock_group' end, p_group::text, '{}');
end $$;

-- Grants -----------------------------------------------------------------------------------------
revoke all on function public.setting_num(text, numeric), public.setting_text(text, text), public.ai_spend_today_usd(),
  public.runtime_settings(), public.log_integrity_event(uuid, text, text, text, boolean), public.is_device_blocked(text)
  from public, anon, authenticated;
grant execute on function public.runtime_settings(), public.log_integrity_event(uuid, text, text, text, boolean),
  public.is_device_blocked(text) to service_role;
revoke all on function public.admin_settings_get(), public.admin_settings_set(text, jsonb), public.admin_integrity(int),
  public.admin_block_device(text, boolean, text), public.admin_revoke_pro(uuid), public.admin_adjust_scans(uuid, int),
  public.admin_force_logout(uuid), public.admin_group(uuid), public.admin_lock_group(uuid, boolean) from public, anon;
grant execute on function public.admin_settings_get(), public.admin_settings_set(text, jsonb), public.admin_integrity(int),
  public.admin_block_device(text, boolean, text), public.admin_revoke_pro(uuid), public.admin_adjust_scans(uuid, int),
  public.admin_force_logout(uuid), public.admin_group(uuid), public.admin_lock_group(uuid, boolean) to authenticated;
