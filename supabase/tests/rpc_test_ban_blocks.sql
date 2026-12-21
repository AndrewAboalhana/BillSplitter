-- A banned member can't add expenses or create groups; unbanned again → works.
do $$
declare a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); g uuid; code text; mb uuid; ok boolean; j jsonb;
begin
  insert into auth.users (id, email, raw_user_meta_data) values (a, 'bn-a@x.com', '{}'), (b, 'bn-b@x.com', '{}');
  perform set_config('request.jwt.claim.sub', a::text, false); g := create_group('Ban g'); code := create_invite(g);
  perform set_config('request.jwt.claim.sub', b::text, false); j := join_group(code); assert (j->>'ok')::boolean, j::text;
  select id into mb from group_members where group_id = g and user_id = b;
  update profiles set banned = true where id = b;
  begin insert into expenses (group_id, title, amount_cents, paid_by, created_by) values (g, 'X', 100, mb, b); ok := false;
  exception when others then ok := sqlerrm = 'banned'; end;
  assert ok, 'banned member blocked from adding';
  begin perform create_group('Nope'); ok := false; exception when others then ok := sqlerrm = 'banned'; end;
  assert ok, 'banned user blocked from creating';
  update profiles set banned = false where id = b;
  insert into expenses (group_id, title, amount_cents, paid_by, created_by) values (g, 'Y', 100, mb, b);
end $$;
