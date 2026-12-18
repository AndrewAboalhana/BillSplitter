-- Admin: non-admin refused, admin reads, ban needs reason + is logged, config patch, campaign/offer save, touch_session.
do $$
declare adm uuid := gen_random_uuid(); u uuid := gen_random_uuid(); c uuid; o uuid; ok boolean; j jsonb; n int;
begin
  insert into auth.users (id, email, raw_user_meta_data) values (adm, 'adm@x.com', '{}'), (u, 'user@x.com', '{}');
  perform set_config('request.jwt.claim.sub', u::text, false);
  begin perform admin_overview(); ok := false; exception when others then ok := sqlerrm = 'not_admin'; end;
  assert ok, 'non-admin refused';
  perform touch_session('android', 105);
  assert (select platform = 'android' and app_version = 105 and last_seen_at is not null from profiles where id = u), 'touch_session';

  update profiles set is_admin = true where id = adm;
  perform set_config('request.jwt.claim.sub', adm::text, false);
  j := admin_overview();
  assert (j ->> 'users')::int >= 2 and (j ->> 'dau')::int >= 1, 'overview counts';
  select count(*) into n from admin_users('user@x', 'all', 50, 0);
  assert n = 1, 'search by email';
  assert (admin_user(u) ->> 'email') = 'user@x.com', 'user detail';

  begin perform admin_set_ban(u, true, ''); ok := false; exception when others then ok := sqlerrm = 'reason_required'; end;
  assert ok, 'ban needs reason';
  perform admin_set_ban(u, true, 'abuse');
  assert is_banned(u), 'banned';
  assert exists (select 1 from admin_users(null, 'banned', 200, 0) x where x.id = u)
     and not exists (select 1 from admin_users(null, 'banned', 200, 0) x where not x.banned), 'banned filter';
  begin perform admin_set_ban(adm, true, 'x'); ok := false; exception when others then ok := sqlerrm = 'cannot_ban_self'; end;
  assert ok, 'no self ban';

  perform admin_update_config('{"flags":{"scan":false},"banner_ar":"صيانة","min_version":3}'::jsonb);
  assert (select bool_and(flags ->> 'scan' = 'false' and banner_ar = 'صيانة' and min_version = 3) from app_config), 'config patch both rows';
  perform admin_update_config('{"flags":{"groups":false}}'::jsonb, 'ios');
  assert (select flags = '{"scan":false,"groups":false}'::jsonb from app_config where platform = 'ios'), 'flags merged';
  assert (select flags = '{"scan":false}'::jsonb from app_config where platform = 'android'), 'other platform untouched';

  c := admin_save_campaign('{"title_ar":"ع","title_en":"T","audience":"free","platforms":["android"],"send_at":"2030-01-01T00:00:00Z"}');
  assert (select audience = 'free' and platforms = '{android}' from campaigns where id = c), 'campaign insert';
  perform admin_save_campaign(jsonb_build_object('id', c, 'active', false, 'platforms', null));
  assert (select not active and platforms is null from campaigns where id = c), 'campaign update';
  o := admin_save_offer('{"shop_name":"S","title_ar":"ع","title_en":"T","audience":"free","langs":["ar"],"min_version":4}');
  assert (select langs = '{ar}' and min_version = 4 from offers where id = o), 'offer insert + targeting';

  perform log_scan_event(u, true, null, 7, 5200);
  perform log_scan_event(u, false, 'blurry', null, 3000);
  j := admin_scan_stats(7);
  assert (j ->> 'total')::int = 2 and (j -> 'errors' ->> 'blurry')::int = 1, 'scan stats';
  assert jsonb_array_length(admin_audit_log(50)) >= 5, 'audit rows';
  assert (admin_groups(10, 0) ->> 'count') is not null, 'groups';
  assert admin_version_counts('android') ? '105', 'version counts';
end $$;
