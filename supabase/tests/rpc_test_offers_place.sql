-- Live-only listing, place fields round-trip, anonymous click counter.
do $$
declare live uuid; fut uuid; n int; r record;
begin
  insert into offers (shop_name, title_ar, title_en, starts_at, maps_url, lat, lng, place_type, address_ar)
    values ('PlaceLive', 'ع', 'e', now() - interval '1 hour', 'https://maps.app.goo.gl/x', 30.1, 31.3, 'cafe', 'مصر الجديدة') returning id into live;
  insert into offers (shop_name, title_ar, title_en, starts_at) values ('PlaceFuture', 'ع', 'e', now() + interval '2 days') returning id into fut;
  select count(*) into n from list_offers('android', 'ar', 100) where shop_name = 'PlaceFuture';
  assert n = 0, 'future offer hidden';
  select * into r from list_offers('android', 'ar', 100) where shop_name = 'PlaceLive';
  assert r.place_type = 'cafe' and r.lat = 30.1 and r.maps_url like 'https://%' and r.address_ar = 'مصر الجديدة', 'place fields';
  perform track_offer_click(live); perform track_offer_click(live); perform track_offer_click(fut);
  assert (select clicks from offers where id = live) = 2 and (select clicks from offers where id = fut) = 0, 'clicks';
  begin insert into offers (shop_name, title_ar, title_en, starts_at, maps_url) values ('Bad', 'ع', 'e', now(), 'javascript:x'); n := -1;
  exception when check_violation then n := 1; end;
  assert n = 1, 'non-https maps url rejected';
end $$;
