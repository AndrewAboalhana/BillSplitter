-- Any member adds expenses; only creator/owner deletes; joining is not capped, creating is (owned groups).
do $$
declare a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); c uuid := gen_random_uuid();
  g1 uuid; g2 uuid; code text; ok boolean; mb uuid; e uuid; j jsonb;
begin
  insert into auth.users (id, email, raw_user_meta_data) values (a, 'gc-a@x.com', '{}'), (b, 'gc-b@x.com', '{}'), (c, 'gc-c@x.com', '{}');
  -- a and c each own one group
  perform set_config('request.jwt.claim.sub', a::text, false); g1 := create_group('A group');
  perform set_config('request.jwt.claim.sub', c::text, false); g2 := create_group('C group');
  -- b owns a group too, then joins both others (joining isn't capped)
  perform set_config('request.jwt.claim.sub', b::text, false); perform create_group('B group');
  perform set_config('request.jwt.claim.sub', a::text, false); code := create_invite(g1);
  perform set_config('request.jwt.claim.sub', b::text, false); j := join_group(code);
  assert (j ->> 'ok')::boolean, 'b joins a group while owning one: ' || j::text;
  perform set_config('request.jwt.claim.sub', c::text, false); code := create_invite(g2);
  perform set_config('request.jwt.claim.sub', b::text, false); j := join_group(code);
  assert (j ->> 'ok')::boolean, 'b joins a second group: ' || j::text;
  -- but b can't create a second own group
  begin perform create_group('B two'); ok := false; exception when others then ok := sqlerrm = 'group_limit'; end;
  assert ok, 'owned cap still applies';
  -- b (member, not owner) adds an expense in a's group
  select id into mb from group_members where group_id = g1 and user_id = b;
  insert into expenses (group_id, title, amount_cents, paid_by, created_by) values (g1, 'Lunch', 1000, mb, b) returning id into e;
  assert exists (select 1 from expenses where id = e), 'member can add';
  -- an outsider can't
  perform set_config('request.jwt.claim.sub', c::text, false);
  begin insert into expenses (group_id, title, amount_cents, paid_by, created_by) values (g1, 'X', 100, mb, c); ok := false;
  exception when others then ok := sqlerrm = 'forbidden'; end;
  assert ok, 'non-member refused';
  -- creator can delete their own expense
  perform set_config('request.jwt.claim.sub', b::text, false); perform delete_expense(e);
  assert not exists (select 1 from expenses where id = e), 'creator deletes';
end $$;
