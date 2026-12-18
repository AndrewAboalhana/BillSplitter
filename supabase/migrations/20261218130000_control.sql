-- Post-release control, all editable from the Supabase Table Editor (no app update needed):
--  1. offers targeting   — audience (all / free / pro), platforms, languages, app version range, specific users.
--  2. campaigns          — your own push notifications (now or at a time, optionally daily / weekly), same targeting.
--  3. app_config extras  — feature flags (jsonb) + a maintenance / announcement banner per platform.
--  4. bans               — profiles.banned blocks scanning (checked in the scan-receipt function).

-- Audience check. On a database without Pro everyone is "free"; the Pro migration redefines this with is_pro().
create or replace function public.audience_matches(p_audience text) returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce(p_audience, 'all') in ('all', 'free')
$$;

-- 1. offers targeting -------------------------------------------------------------------------
alter table public.offers add column if not exists audience text not null default 'all' check (audience in ('all', 'free', 'pro'));
alter table public.offers add column if not exists platforms text[];   -- null = all; {'android'} / {'ios'}
alter table public.offers add column if not exists langs text[];       -- null = all; {'ar'} / {'en'}
alter table public.offers add column if not exists min_version int;    -- null = no minimum (versionCode / CFBundleVersion)
alter table public.offers add column if not exists max_version int;
alter table public.offers add column if not exists user_ids uuid[];    -- null = everyone; else only these accounts

create or replace function public.list_offers(p_platform text, p_lang text, p_version int)
returns table (id uuid, shop_name text, title_ar text, title_en text, subtitle_ar text, subtitle_en text, starts_at timestamptz)
language sql stable security definer set search_path = public as $$
  select o.id, o.shop_name, o.title_ar, o.title_en, o.subtitle_ar, o.subtitle_en, o.starts_at
  from offers o
  where o.active and (o.ends_at is null or o.ends_at > now())
    and (o.platforms is null or p_platform = any (o.platforms))
    and (o.langs is null or p_lang = any (o.langs))
    and (o.min_version is null or p_version >= o.min_version)
    and (o.max_version is null or p_version <= o.max_version)
    and (o.user_ids is null or auth.uid() = any (o.user_ids))
    and public.audience_matches(o.audience)
  order by o.starts_at asc limit 10;
$$;
grant execute on function public.list_offers(text, text, int) to anon, authenticated;

-- 3. flags + banner ---------------------------------------------------------------------------
-- flags: {"scan": true, "groups": true, "offers": true, "pro": true} — a missing key = on.
alter table public.app_config add column if not exists flags jsonb not null default '{}'::jsonb;
alter table public.app_config add column if not exists banner_ar text not null default '';
alter table public.app_config add column if not exists banner_en text not null default '';
alter table public.app_config add column if not exists banner_kind text not null default 'info' check (banner_kind in ('info', 'warning'));
alter table public.app_config add column if not exists banner_until timestamptz;  -- null = until cleared
-- Where "ابعتلنا رأيك" sends mail (blank = row hidden).
alter table public.app_config add column if not exists support_email text not null default '';

-- 4. bans -------------------------------------------------------------------------------------
alter table public.profiles add column if not exists banned boolean not null default false;
create or replace function public.is_banned(p_user uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce((select banned from profiles where id = p_user), false)
$$;
revoke execute on function public.is_banned(uuid) from public, anon, authenticated;
grant execute on function public.is_banned(uuid) to service_role;

-- 2. campaigns --------------------------------------------------------------------------------
alter table public.notifications drop constraint if exists notifications_kind_check;
alter table public.notifications add constraint notifications_kind_check
  check (kind in ('expense_added', 'settlement', 'due_soon', 'reminder', 'announcement'));
-- Announcements aren't about a group.
alter table public.notifications alter column group_id drop not null;

create table if not exists public.campaigns (
  id         uuid primary key default gen_random_uuid(),
  title_ar   text not null,
  title_en   text not null,
  body_ar    text not null default '',
  body_en    text not null default '',
  route      text not null default '' check (route in ('', 'home', 'scan', 'groups', 'history', 'pro', 'settings')),
  audience   text not null default 'all' check (audience in ('all', 'free', 'pro')),
  platforms  text[],
  user_ids   uuid[],
  send_at    timestamptz not null default now(),
  repeat     text not null default 'none' check (repeat in ('none', 'daily', 'weekly')),
  active     boolean not null default true,
  sent_at    timestamptz,
  created_at timestamptz not null default now()
);
alter table public.campaigns enable row level security;  -- no policies: only the dashboard / service role

create or replace function public.audience_matches_user(p_audience text, p_user uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce(p_audience, 'all') in ('all', 'free')
$$;

-- Sends every due campaign once (then moves repeating ones to their next time). Each target gets a row in
-- notifications (feed) — the existing push trigger delivers it to their phones.
create or replace function public.send_due_campaigns() returns int
language plpgsql security definer set search_path = public as $$
declare c record; n int := 0; k int;
begin
  for c in select * from campaigns where active and send_at <= now() and (sent_at is null or sent_at < send_at) for update skip locked loop
    insert into notifications (user_id, group_id, kind, title_ar, title_en, body_ar, body_en, data)
    select p.id, null, 'announcement', c.title_ar, c.title_en, c.body_ar, c.body_en,
           jsonb_build_object('campaign_id', c.id, 'route', c.route)
    from profiles p
    where not p.banned
      and (c.user_ids is null or p.id = any (c.user_ids))
      and (c.platforms is null or exists (select 1 from device_tokens d where d.user_id = p.id and d.platform = any (c.platforms)))
      and public.audience_matches_user(c.audience, p.id);
    get diagnostics k = row_count; n := n + k;
    update campaigns set sent_at = now(),
      send_at = case c.repeat when 'daily' then c.send_at + interval '1 day' when 'weekly' then c.send_at + interval '7 days' else c.send_at end,
      active = c.repeat <> 'none'
    where id = c.id;
  end loop;
  return n;
end $$;
revoke execute on function public.send_due_campaigns() from public, anon, authenticated;

do $$
begin
  if exists (select 1 from pg_available_extensions where name = 'pg_cron') then
    create extension if not exists pg_cron;
    perform cron.schedule('send-campaigns', '* * * * *', 'select public.send_due_campaigns()');
  end if;
end $$;
