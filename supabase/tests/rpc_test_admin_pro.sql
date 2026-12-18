-- Admin Pro: grant makes is_pro true, extends, is logged; stats readable.
do $$
declare adm uuid := gen_random_uuid(); u uuid := gen_random_uuid();
begin
  insert into auth.users (id, email, raw_user_meta_data) values (adm, 'admp@x.com', '{}'), (u, 'up@x.com', '{}');
  update profiles set is_admin = true where id = adm;
  perform set_config('request.jwt.claim.sub', adm::text, false);
  assert not is_pro(u), 'free first';
  perform admin_grant_pro(u, 7);
  assert is_pro(u), 'granted';
  perform admin_grant_pro(u, 7);
  assert (select expires_at > now() + interval '13 days' from entitlements where user_id = u), 'extended';
  assert (admin_pro_stats() ->> 'granted')::int >= 1, 'stats';
  assert exists (select 1 from admin_audit where action = 'grant_pro' and target = u::text), 'logged';
end $$;
