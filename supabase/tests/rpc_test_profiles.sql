-- Profiles v2: username rules, Pro-only title, private/blocked visibility, no money in public read, reports.
do $$
declare a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); c uuid := gen_random_uuid();
  ok boolean; j jsonb; g uuid; code text; i int;
begin
  insert into auth.users (id, email) values (a, 'pa@x.com'), (b, 'pb@x.com'), (c, 'pc@x.com');
  perform set_config('request.jwt.claim.sub', a::text, false);
  perform update_profile('Andrew', 'Andrew_1', null, null, false);
  assert (select username from profiles where id = a) = 'andrew_1', 'username lowercased';
  begin perform update_profile('A', 'andrew_1', 'pizza_king', null, false); ok := false;
  exception when others then ok := sqlerrm = 'pro_required'; end;
  assert ok, 'title is pro-only';
  begin perform update_profile('A', 'x', null, null, false); ok := false;
  exception when others then ok := sqlerrm = 'bad_username'; end;
  assert ok, 'short username rejected';
  perform set_config('request.jwt.claim.sub', b::text, false);
  assert not username_available('ANDREW_1'), 'taken';
  begin perform update_profile('B', 'andrew_1', null, null, false); ok := false;
  exception when others then ok := sqlerrm = 'username_taken'; end;
  assert ok, 'duplicate rejected';
  perform update_profile('Bee', 'bee', null, null, false);
  j := get_public_profile('andrew_1');
  assert (j ->> 'found')::boolean and j ->> 'name' = 'Andrew', 'public read';
  assert not (j ? 'month_cents') and not (j ? 'friends') and not (j ? 'email') and j -> 'instapay' = 'null'::jsonb, 'no private data';
  -- private: hidden from strangers, visible to group mates
  perform set_config('request.jwt.claim.sub', a::text, false);
  perform update_profile('Andrew', 'andrew_1', null, null, true);
  perform set_config('request.jwt.claim.sub', b::text, false);
  assert not (get_public_profile('andrew_1') ->> 'found')::boolean, 'private hidden';
  perform set_config('request.jwt.claim.sub', a::text, false); g := create_group('G'); code := create_invite(g);
  perform set_config('request.jwt.claim.sub', b::text, false); perform join_group(code);
  j := get_public_profile('andrew_1');
  assert (j ->> 'found')::boolean and jsonb_array_length(j -> 'shared_groups') = 1, 'mate sees private + shared group';
  -- block hides both ways
  perform block_profile(a, true);
  assert not (get_public_profile('andrew_1') ->> 'found')::boolean, 'blocked hidden';
  perform set_config('request.jwt.claim.sub', a::text, false);
  assert not (get_public_profile('bee') ->> 'found')::boolean, 'blocker hidden from blocked';
  -- report + admin
  perform set_config('request.jwt.claim.sub', c::text, false);
  perform report_profile(a, 'name');
  begin perform admin_profile_reports(10); ok := false; exception when others then ok := sqlerrm = 'forbidden'; end;
  assert ok, 'reports admin-only';
  update profiles set is_admin = true where id = c;
  assert jsonb_array_length(admin_profile_reports(10)) = 1, 'report listed';
  perform admin_resolve_profile(a, 'reset');
  assert (select username is null and display_name = 'User' from profiles where id = a), 'reset clears';
  assert jsonb_array_length(admin_profile_reports(10)) = 0, 'handled';
  -- group mates' usernames + lookup rate limit
  perform set_config('request.jwt.claim.sub', b::text, false);
  assert jsonb_array_length(group_member_usernames(g)) >= 1, 'mate usernames';
  delete from profile_lookups;
  for i in 1..30 loop perform get_public_profile('nobody_' || i); end loop;
  begin perform get_public_profile('bee'); ok := false; exception when others then ok := sqlerrm = 'rate_limited'; end;
  assert ok, 'lookups rate limited';
  -- own profile has stats
  perform set_config('request.jwt.claim.sub', a::text, false);
  j := get_my_profile();
  assert (j ->> 'level')::int >= 1 and jsonb_array_length(j -> 'badges') = 6 and j ->> 'email' = 'pa@x.com', 'my profile';
end $$;
