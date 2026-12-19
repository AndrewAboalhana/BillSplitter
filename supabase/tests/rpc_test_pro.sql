\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;
insert into auth.users (id, email, raw_user_meta_data) values
 ('00000000-0000-0000-0000-00000000bb01','p@x.com','{"display_name":"Pro"}'),
 ('00000000-0000-0000-0000-00000000bb02','q@x.com','{"display_name":"Other"}');

do $$
declare p uuid := '00000000-0000-0000-0000-00000000bb01'; o uuid := '00000000-0000-0000-0000-00000000bb02';
  g1 uuid; g2 uuid; m1 uuid; m2 uuid; r jsonb;
begin
  perform pg_temp.as_user(p);
  assert not is_pro(), 'free by default';
  begin perform save_person('Ali'); assert false, 'pro only'; exception when others then assert sqlerrm='pro_required', sqlerrm; end;

  insert into entitlements values (p,'pro_monthly','active', now()+interval '30 days','h', now());
  assert is_pro() and (my_entitlement()->>'pro')::boolean, 'now pro';
  g1 := create_group('G1'); g2 := create_group('G2');          -- unlimited for pro
  select id into m1 from group_members where group_id=g1 and user_id=p;
  select id into m2 from group_members where group_id=g2 and user_id=p;
  perform create_expense(g2,'Lunch',1000,m2,jsonb_build_array(jsonb_build_object('member_id',m2,'share_cents',1000)));
  perform save_person('Ali'); perform save_person('ali');       -- dedupe by lower(name)
  assert (select count(*) from list_saved_people())=1 and lower((select name from list_saved_people()))='ali', 'visible for pro';

  -- same-transaction inserts share now(): make g1 clearly the oldest (real groups are created at different times)
  update group_members set joined_at = now() - interval '1 day' where group_id = g1;
  -- Pro lapses: g1 (oldest) stays writable, g2 becomes read-only, names get hidden but kept
  update entitlements set expires_at = now()-interval '1 day' where user_id=p;
  assert not is_pro(), 'lapsed';
  perform create_expense(g1,'Ok',500,m1,jsonb_build_array(jsonb_build_object('member_id',m1,'share_cents',500)));
  begin perform create_expense(g2,'Nope',500,m2,jsonb_build_array(jsonb_build_object('member_id',m2,'share_cents',500)));
    assert false, 'g2 must be read only'; exception when others then assert sqlerrm='group_read_only', sqlerrm; end;
  begin perform add_ghost_member(g2,'X'); assert false, 'ghost blocked'; exception when others then assert sqlerrm='group_read_only', sqlerrm; end;
  begin perform create_invite(g2); assert false, 'invite blocked'; exception when others then assert sqlerrm='group_read_only', sqlerrm; end;
  begin perform record_settlement(g2,m2,m2,1); assert false; exception when others then assert sqlerrm in ('group_read_only','invalid_member'), sqlerrm; end;
  begin perform create_group('G3'); assert false, 'cap'; exception when others then assert sqlerrm='group_limit', sqlerrm; end;
  assert (select count(*) from list_saved_people())=1 and (select name from list_saved_people()) is null
     and (select locked from list_saved_people()), 'names hidden, row kept';
  assert (select count(*) from saved_people where user_id=p)=1, 'still in DB';
  -- leaving a read-only group is allowed
  perform leave_group(g2);
end $$;
