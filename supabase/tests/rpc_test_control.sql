-- Control: offer targeting, campaigns fan-out + repeat, bans, flags column.
do $$
declare a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); n int;
begin
  insert into auth.users (id, email, raw_user_meta_data) values (a, 'ctl-a@x.com', '{}'), (b, 'ctl-b@x.com', '{}');
  insert into offers (shop_name, title_ar, title_en, starts_at) values ('All', 'ع', 'e', now());
  insert into offers (shop_name, title_ar, title_en, starts_at, platforms) values ('iOS', 'ع', 'e', now(), '{ios}');
  insert into offers (shop_name, title_ar, title_en, starts_at, min_version) values ('New', 'ع', 'e', now(), 10);
  insert into offers (shop_name, title_ar, title_en, starts_at, langs) values ('En', 'ع', 'e', now(), '{en}');
  insert into offers (shop_name, title_ar, title_en, starts_at, user_ids) values ('OnlyB', 'ع', 'e', now(), array[b]);
  perform set_config('request.jwt.claim.sub', a::text, false);
  select count(*) into n from list_offers('android', 'ar', 5) where shop_name in ('All', 'iOS', 'New', 'En', 'OnlyB');
  assert n = 1, 'android/ar/v5/a sees only All, got ' || n;
  perform set_config('request.jwt.claim.sub', b::text, false);
  select count(*) into n from list_offers('ios', 'en', 12) where shop_name in ('All', 'iOS', 'New', 'En', 'OnlyB');
  assert n = 5, 'ios/en/v12/b sees all five, got ' || n;

  update profiles set banned = true where id = b;
  assert is_banned(b) and not is_banned(a), 'ban flag';
  insert into campaigns (title_ar, title_en, send_at, repeat) values ('مرحبا', 'Hi', now() - interval '1 minute', 'daily');
  perform send_due_campaigns();
  assert (select count(*) from notifications where kind = 'announcement' and user_id = a) = 1, 'a got it';
  assert (select count(*) from notifications where kind = 'announcement' and user_id = b) = 0, 'banned b skipped';
  assert (select send_at > now() from campaigns where title_en = 'Hi'), 'daily moved to tomorrow';
  perform send_due_campaigns();
  assert (select count(*) from notifications where kind = 'announcement' and user_id = a) = 1, 'not sent twice';
  assert (select flags = '{}'::jsonb from app_config where platform = 'android'), 'flags default';
end $$;
