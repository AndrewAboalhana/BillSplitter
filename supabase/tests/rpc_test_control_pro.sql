-- Pro targeting: a Pro user gets 'pro' campaigns and not 'free' ones.
do $$
declare p uuid := gen_random_uuid(); f uuid := gen_random_uuid();
begin
  insert into auth.users (id, email, raw_user_meta_data) values (p, 'cp-p@x.com', '{}'), (f, 'cp-f@x.com', '{}');
  insert into entitlements values (p, 'split_pro', 'active', now() + interval '30 days', 'cp1', now());
  insert into campaigns (title_ar, title_en, audience, send_at, user_ids) values ('برو', 'ProOnly', 'pro', now() - interval '1 minute', array[p, f]);
  insert into campaigns (title_ar, title_en, audience, send_at, user_ids) values ('مجاني', 'FreeOnly', 'free', now() - interval '1 minute', array[p, f]);
  perform send_due_campaigns();
  assert (select count(*) from notifications where title_en = 'ProOnly' and user_id = p) = 1, 'pro got pro';
  assert (select count(*) from notifications where title_en = 'ProOnly' and user_id = f) = 0, 'free not pro';
  assert (select count(*) from notifications where title_en = 'FreeOnly' and user_id = f) = 1, 'free got free';
  assert (select count(*) from notifications where title_en = 'FreeOnly' and user_id = p) = 0, 'pro not free';
end $$;
