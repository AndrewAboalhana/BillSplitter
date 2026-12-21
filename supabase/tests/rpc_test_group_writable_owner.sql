-- Pro: a free member who joined several groups can write in all of them while each owner is within the cap.
do $$
declare a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); c uuid := gen_random_uuid();
  g1 uuid; g2 uuid; code text; j jsonb;
begin
  insert into auth.users (id, email, raw_user_meta_data) values (a, 'gw-a@x.com', '{}'), (b, 'gw-b@x.com', '{}'), (c, 'gw-c@x.com', '{}');
  perform set_config('request.jwt.claim.sub', b::text, false); perform create_group('B own');
  perform set_config('request.jwt.claim.sub', a::text, false); g1 := create_group('A g'); code := create_invite(g1);
  perform set_config('request.jwt.claim.sub', b::text, false); j := join_group(code); assert (j->>'ok')::boolean, j::text;
  perform set_config('request.jwt.claim.sub', c::text, false); g2 := create_group('C g'); code := create_invite(g2);
  perform set_config('request.jwt.claim.sub', b::text, false); j := join_group(code); assert (j->>'ok')::boolean, j::text;
  assert group_is_writable(g1, b) and group_is_writable(g2, b), 'joined groups writable for a free member';
end $$;
