-- Upcoming partner offers ("قريباً مع Split") shown on Home and in Notifications.
-- Read-only for clients (RLS select for anon + authenticated); rows are managed from the dashboard / service role.
create table if not exists public.offers (
  id          uuid primary key default gen_random_uuid(),
  shop_name   text not null,
  title_ar    text not null,
  title_en    text not null,
  subtitle_ar text not null default '',
  subtitle_en text not null default '',
  starts_at   timestamptz not null,
  ends_at     timestamptz,
  active      boolean not null default true,
  created_at  timestamptz not null default now()
);
alter table public.offers enable row level security;
drop policy if exists offers_read on public.offers;
create policy offers_read on public.offers for select to anon, authenticated
  using (active and (ends_at is null or ends_at > now()));
create index if not exists offers_starts_idx on public.offers (starts_at);
grant select on public.offers to anon, authenticated;
