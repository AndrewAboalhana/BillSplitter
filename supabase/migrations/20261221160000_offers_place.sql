-- Offers become live deals with an optional place (2026-12-21):
-- * Only offers that already started are listed (no more "coming soon").
-- * Optional place info per offer: type (restaurant/cafe/other), address, Google Maps link or lat/lng, phone,
--   longer details/terms, and a badge text. All set from the admin dashboard.
-- * Aggregate tap counter per offer (no user id stored) so partners can see how often their offer was opened.
-- Created by Andrew Abo Alhana — AA

alter table public.offers add column if not exists place_type text check (place_type in ('restaurant', 'cafe', 'other'));
alter table public.offers add column if not exists address_ar text not null default '';
alter table public.offers add column if not exists address_en text not null default '';
alter table public.offers add column if not exists maps_url text check (maps_url is null or maps_url ~* '^https://');
alter table public.offers add column if not exists lat double precision check (lat is null or lat between -90 and 90);
alter table public.offers add column if not exists lng double precision check (lng is null or lng between -180 and 180);
alter table public.offers add column if not exists phone text not null default '';
alter table public.offers add column if not exists details_ar text not null default '';
alter table public.offers add column if not exists details_en text not null default '';
alter table public.offers add column if not exists badge_ar text not null default '';
alter table public.offers add column if not exists badge_en text not null default '';
alter table public.offers add column if not exists clicks bigint not null default 0;

drop function if exists public.list_offers(text, text, int);
create function public.list_offers(p_platform text, p_lang text, p_version int)
returns table (id uuid, shop_name text, title_ar text, title_en text, subtitle_ar text, subtitle_en text, starts_at timestamptz,
               ends_at timestamptz, place_type text, address_ar text, address_en text, maps_url text, lat double precision,
               lng double precision, phone text, details_ar text, details_en text, badge_ar text, badge_en text)
language sql stable security definer set search_path = public as $$
  select o.id, o.shop_name, o.title_ar, o.title_en, o.subtitle_ar, o.subtitle_en, o.starts_at,
         o.ends_at, o.place_type, o.address_ar, o.address_en, o.maps_url, o.lat, o.lng, o.phone, o.details_ar, o.details_en, o.badge_ar, o.badge_en
  from offers o
  where o.active and o.starts_at <= now() and (o.ends_at is null or o.ends_at > now())
    and (o.platforms is null or p_platform = any (o.platforms))
    and (o.langs is null or p_lang = any (o.langs))
    and (o.min_version is null or p_version >= o.min_version)
    and (o.max_version is null or p_version <= o.max_version)
    and (o.user_ids is null or auth.uid() = any (o.user_ids))
    and public.audience_matches(o.audience)
  order by o.starts_at desc limit 10;
$$;
grant execute on function public.list_offers(text, text, int) to anon, authenticated;

-- Counts one tap on a live offer. Stores nothing about the caller.
create or replace function public.track_offer_click(p_id uuid) returns void
language sql security definer set search_path = public as $$
  update offers set clicks = clicks + 1 where id = p_id and active and starts_at <= now() and (ends_at is null or ends_at > now());
$$;
revoke all on function public.track_offer_click(uuid) from public;
grant execute on function public.track_offer_click(uuid) to anon, authenticated;

-- Admin save: same as before plus the place fields (a key present = set it; JSON null clears nullable ones).
create or replace function public.admin_save_offer(p jsonb) returns uuid
language plpgsql security definer set search_path = public as $$
declare v_id uuid := (p ->> 'id')::uuid;
begin
  perform assert_admin();
  if v_id is null then
    insert into offers (shop_name, title_ar, title_en, subtitle_ar, subtitle_en, starts_at, ends_at, active)
    values (p ->> 'shop_name', p ->> 'title_ar', p ->> 'title_en', coalesce(p ->> 'subtitle_ar', ''), coalesce(p ->> 'subtitle_en', ''),
      coalesce((p ->> 'starts_at')::timestamptz, now()), (p ->> 'ends_at')::timestamptz, coalesce((p ->> 'active')::boolean, true))
    returning id into v_id;
  else
    update offers set shop_name = coalesce(p ->> 'shop_name', shop_name), title_ar = coalesce(p ->> 'title_ar', title_ar),
      title_en = coalesce(p ->> 'title_en', title_en), subtitle_ar = coalesce(p ->> 'subtitle_ar', subtitle_ar),
      subtitle_en = coalesce(p ->> 'subtitle_en', subtitle_en), starts_at = coalesce((p ->> 'starts_at')::timestamptz, starts_at),
      ends_at = case when p ? 'ends_at' then (p ->> 'ends_at')::timestamptz else ends_at end,
      active = coalesce((p ->> 'active')::boolean, active)
    where id = v_id;
  end if;
  update offers set
    audience = coalesce(p ->> 'audience', audience),
    platforms = case when p ? 'platforms' then case when jsonb_typeof(p -> 'platforms') = 'array' then array(select jsonb_array_elements_text(p -> 'platforms')) end else platforms end,
    langs = case when p ? 'langs' then case when jsonb_typeof(p -> 'langs') = 'array' then array(select jsonb_array_elements_text(p -> 'langs')) end else langs end,
    min_version = case when p ? 'min_version' then (p ->> 'min_version')::int else min_version end,
    max_version = case when p ? 'max_version' then (p ->> 'max_version')::int else max_version end,
    user_ids = case when p ? 'user_ids' then case when jsonb_typeof(p -> 'user_ids') = 'array' then array(select jsonb_array_elements_text(p -> 'user_ids')::uuid) end else user_ids end,
    place_type = case when p ? 'place_type' then nullif(p ->> 'place_type', '') else place_type end,
    address_ar = case when p ? 'address_ar' then coalesce(p ->> 'address_ar', '') else address_ar end,
    address_en = case when p ? 'address_en' then coalesce(p ->> 'address_en', '') else address_en end,
    maps_url = case when p ? 'maps_url' then nullif(trim(p ->> 'maps_url'), '') else maps_url end,
    lat = case when p ? 'lat' then (p ->> 'lat')::double precision else lat end,
    lng = case when p ? 'lng' then (p ->> 'lng')::double precision else lng end,
    phone = case when p ? 'phone' then coalesce(p ->> 'phone', '') else phone end,
    details_ar = case when p ? 'details_ar' then coalesce(p ->> 'details_ar', '') else details_ar end,
    details_en = case when p ? 'details_en' then coalesce(p ->> 'details_en', '') else details_en end,
    badge_ar = case when p ? 'badge_ar' then coalesce(p ->> 'badge_ar', '') else badge_ar end,
    badge_en = case when p ? 'badge_en' then coalesce(p ->> 'badge_en', '') else badge_en end
  where id = v_id;
  perform admin_log('save_offer', v_id::text, p);
  return v_id;
end $$;
