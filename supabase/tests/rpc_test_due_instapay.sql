-- Run after both migrations. Raises on first failure.
\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;

insert into auth.users (id, email, raw_user_meta_data) values
 ('00000000-0000-0000-0000-0000000000d4','d@x.com','{"display_name":"Dina"}'),
 ('00000000-0000-0000-0000-0000000000e5','e@x.com','{"display_name":"Omar"}');

do $$
declare d uuid := '00000000-0000-0000-0000-0000000000d4'; o uuid := '00000000-0000-0000-0000-0000000000e5';
  g uuid; code text; r jsonb;
begin
  perform pg_temp.as_user(d);
  g := create_group('Due');
  code := create_invite(g);
  perform pg_temp.as_user(o);
  r := join_group(code); assert (r->>'ok')::boolean, 'join '||r;

  -- only the owner sets the due date; past dates rejected; NULL clears
  begin perform set_group_due_date(g, current_date + 3); assert false; exception when others then assert sqlerrm='forbidden', sqlerrm; end;
  perform pg_temp.as_user(d);
  perform set_group_due_date(g, current_date + 3);
  assert (select settle_due_date from groups where id=g)=current_date+3, 'due set';
  begin perform set_group_due_date(g, current_date - 1); assert false; exception when others then assert sqlerrm='invalid_date', sqlerrm; end;
  perform set_group_due_date(g, null);
  assert (select settle_due_date from groups where id=g) is null, 'due cleared';

  -- instapay: own profile only, trimmed, visible to group mates through balances, empty clears
  perform set_instapay_address('  dina@instapay  ');
  assert (select instapay_address from profiles where id=d)='dina@instapay', 'trimmed';
  perform pg_temp.as_user(o);
  assert (select instapay_address from get_group_balances(g) where user_id=d)='dina@instapay', 'visible to mate';
  assert (select instapay_address from profiles where id=o) is null, 'other profile untouched';
  perform pg_temp.as_user(d);
  perform set_instapay_address('');
  assert (select instapay_address from profiles where id=d) is null, 'cleared';
  begin perform set_instapay_address('ab'); assert false; exception when check_violation then null; end;
  raise notice 'DUE_INSTAPAY_TESTS_PASSED';
end $$;
