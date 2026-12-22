-- Remote config: FNV bucket matches the app, rollout pct / allow-list / min version, maintenance, server enforcement.
do $$
declare u uuid := '00000000-0000-0000-0000-000000000001'; o uuid := gen_random_uuid(); g uuid; j jsonb;
begin
  assert fnv1a32('profiles:00000000-0000-0000-0000-000000000001') = 3144425824, 'fnv vector';
  assert fnv1a32('scan:عربي') = 2243693477, 'fnv utf8 vector';
  assert rollout_bucket('profiles', u) = 24, 'bucket';
  insert into auth.users (id, email) values (u, 'rc-u@x.com'), (o, 'rc-o@x.com');
  update profiles set platform = 'android', app_version = 5 where id = u;
  assert feature_on('profiles', u), 'default on';
  update app_config set rollouts = '{"profiles": {"pct": 20}}' where platform = 'android';
  assert not feature_on('profiles', u), 'bucket 24 >= 20 → off';
  update app_config set rollouts = '{"profiles": {"pct": 30}}' where platform = 'android';
  assert feature_on('profiles', u), 'bucket 24 < 30 → on';
  update app_config set rollouts = '{"profiles": {"pct": 0, "users": ["00000000-0000-0000-0000-000000000001"]}}' where platform = 'android';
  assert feature_on('profiles', u), 'allow-list wins';
  update app_config set rollouts = '{"profiles": {"min_version": 6}}' where platform = 'android';
  assert not feature_on('profiles', u), 'min version';
  -- server enforcement: profiles off → not found
  update app_config set rollouts = '{}', flags = flags || '{"profiles": false}' where platform = 'android';
  perform set_config('request.jwt.claim.sub', o::text, false);
  perform update_profile('Other', 'other_user', null, null, false);
  perform set_config('request.jwt.claim.sub', u::text, false);
  j := get_public_profile('other_user');
  assert not (j ->> 'found')::boolean, 'profiles flag enforced';
  update app_config set flags = flags - 'profiles';
  -- groups flag + maintenance stop writes
  g := create_group('RC');
  assert group_is_writable(g, u), 'writable';
  update app_config set maintenance = true where platform = 'android';
  assert not group_is_writable(g, u), 'maintenance blocks writes';
  update app_config set maintenance = false;
  update app_config set flags = flags || '{"groups": false}' where platform = 'android';
  assert not group_is_writable(g, u), 'groups flag blocks writes';
  update app_config set flags = flags - 'groups';
end $$;
