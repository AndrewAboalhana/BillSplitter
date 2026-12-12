\set ON_ERROR_STOP on
insert into auth.users (id, email, raw_user_meta_data) values ('00000000-0000-0000-0000-00000000bb09','w@x.com','{}');
-- group_writable() mirrors the write guard
do $$
declare p uuid := '00000000-0000-0000-0000-00000000bb09'; g uuid; g2 uuid;
begin
  perform set_config('request.jwt.claim.sub', p::text, false);
  g := create_group('Writable');
  assert group_writable(g), 'single free group is writable';
  insert into entitlements values (p,'pro_monthly','active', now()+interval '30 days','h9', now());
  g2 := create_group('Second');
  update group_members set joined_at = now() - interval '2 days' where group_id = g and user_id = p;
  update entitlements set expires_at = now() - interval '1 day' where user_id = p;
  assert group_writable(g), 'oldest stays writable';
  assert not group_writable(g2), 'newer is read-only';
  raise notice 'GROUP_WRITABLE_TESTS_PASSED';
end $$;
