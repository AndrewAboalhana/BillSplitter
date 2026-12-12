-- Force / soft update. One row per platform:
--   min_version    : builds below this are blocked (full-screen "update required").
--   latest_version : builds below this get a dismissible "new version" prompt.
-- Version = Android versionCode / iOS CFBundleVersion. Readable by anyone (the check runs before sign-in).
create table if not exists public.app_config (
  platform text primary key check (platform in ('android', 'ios')),
  min_version int not null default 1 check (min_version >= 1),
  latest_version int not null default 1 check (latest_version >= 1),
  store_url text not null default '',
  message_ar text not null default '',
  message_en text not null default '',
  updated_at timestamptz not null default now()
);
alter table public.app_config enable row level security;
drop policy if exists app_config_read on public.app_config;
create policy app_config_read on public.app_config for select to anon, authenticated using (true);
grant select on public.app_config to anon, authenticated;

insert into public.app_config (platform, min_version, latest_version, store_url) values
  ('android', 1, 1, 'https://play.google.com/store/apps/details?id=com.aa.split'),
  ('ios', 1, 1, '')
on conflict (platform) do nothing;
