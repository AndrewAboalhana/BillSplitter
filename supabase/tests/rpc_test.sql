-- Run against a scratch DB after the migration (see supabase/README.md). Raises on first failure.
\set ON_ERROR_STOP on
create or replace function pg_temp.as_user(u uuid) returns void language plpgsql as $$
begin perform set_config('request.jwt.claim.sub', u::text, false); end $$;

insert into auth.users (id, email, raw_user_meta_data) values
 ('00000000-0000-0000-0000-0000000000a1','a@x.com','{"display_name":"Andrew"}'),
 ('00000000-0000-0000-0000-0000000000b2','b@x.com','{}'),
 ('00000000-0000-0000-0000-0000000000c3','c@x.com','{}');

do $$
declare a uuid := '00000000-0000-0000-0000-0000000000a1'; b uuid := '00000000-0000-0000-0000-0000000000b2';
  c uuid := '00000000-0000-0000-0000-0000000000c3';
  g uuid; ghost uuid; code text; r jsonb; ma uuid; mb uuid; e uuid; bal record; q record; i int; ok boolean;
begin
  assert (select display_name from profiles where id=a)='Andrew', 'profile from metadata';
  assert (select display_name from profiles where id=b)='b', 'profile from email';

  -- group + ghost + invite
  perform pg_temp.as_user(a);
  g := create_group('Trip');
  ghost := add_ghost_member(g, 'Mina');
  code := create_invite(g);
  assert length(code)=10, 'code length';
  assert not exists (select 1 from group_invites where code_hash = convert_to(code,'UTF8')), 'hash only';

  -- bad codes & throttle
  perform pg_temp.as_user(b);
  for i in 1..10 loop r := join_group('WRONGCODE'||i); assert r->>'error'='invalid_invite'; end loop;
  r := join_group(code); assert r->>'error'='too_many_attempts', 'throttle: '||r;
  delete from join_attempts;

  -- preview then join (lowercase + dashes tolerated)
  r := preview_invite(lower(substr(code,1,4)||'-'||substr(code,5))); assert (r->>'ok')::boolean and r->>'group_name'='Trip', 'preview '||r;
  r := join_group(code); assert (r->>'ok')::boolean and not (r->>'already_member')::boolean, 'join '||r;
  r := join_group(code); assert (r->>'already_member')::boolean, 'idempotent join';
  assert is_group_member(g), 'b member';
  assert (select count(*) from group_members where group_id=g)=3, 'members=3';

  -- non-member cannot read / write
  perform pg_temp.as_user(c);
  assert not is_group_member(g);
  begin perform create_invite(g); assert false,'should fail'; exception when others then assert sqlerrm='forbidden', sqlerrm; end;
  begin perform get_group_balances(g); assert false; exception when others then assert sqlerrm='forbidden', sqlerrm; end;

  -- expenses
  perform pg_temp.as_user(a);
  select id into ma from group_members where group_id=g and user_id=a;
  select id into mb from group_members where group_id=g and user_id=b;
  begin perform create_expense(g,'Dinner',10000,ma,jsonb_build_array(jsonb_build_object('member_id',ma,'share_cents',3000),jsonb_build_object('member_id',mb,'share_cents',3000))); assert false;
  exception when others then assert sqlerrm='splits_mismatch', sqlerrm; end;
  e := create_expense(g,'Dinner',10000,ma,jsonb_build_array(
        jsonb_build_object('member_id',ma,'share_cents',3334),
        jsonb_build_object('member_id',mb,'share_cents',3333),
        jsonb_build_object('member_id',ghost,'share_cents',3333)));
  select balance_cents into bal from get_group_balances(g) where member_id=ma; assert bal.balance_cents=6666, 'payer +6666';
  perform record_settlement(g, mb, ma, 3333);
  select balance_cents into bal from get_group_balances(g) where member_id=mb; assert bal.balance_cents=0, 'b settled';
  assert (select sum(balance_cents)::bigint from get_group_balances(g))=0, 'sum zero';

  -- ghost claim invite
  code := create_invite(g, ghost);
  perform pg_temp.as_user(c);
  r := join_group(code); assert (r->>'ok')::boolean;
  assert (select user_id from group_members where id=ghost)=c, 'ghost claimed by c';
  assert (select ghost_name from group_members where id=ghost) is null;
  assert (select balance_cents from get_group_balances(g) where member_id=ghost)=-3333, 'history kept';

  -- non-owner cannot delete others' expense; owner can
  perform pg_temp.as_user(b);
  begin perform delete_expense(e); assert false; exception when others then assert sqlerrm='forbidden', sqlerrm; end;

  -- scan quota: 5/day
  for i in 1..5 loop select * into q from consume_scan_quota(a); assert q.allowed, 'scan '||i; end loop;
  select * into q from consume_scan_quota(a); assert not q.allowed and q.used=5 and q.daily_limit=5, '6th blocked';
  perform refund_scan_quota(a);
  select * into q from consume_scan_quota(a); assert q.allowed, 'refund frees one';
  perform pg_temp.as_user(a);
  select * into q from get_scan_quota(); assert q.remaining=0, 'remaining 0';

  -- leave + account deletion keep history
  perform pg_temp.as_user(b);
  perform leave_group(g);
  assert (select ghost_name from group_members where id=mb)='b', 'leaver became ghost';
  delete from auth.users where id=a;   -- owner account deleted
  assert (select role from group_members where user_id=c and group_id=g)='owner', 'ownership passed to c';
  assert (select ghost_name from group_members where id=ma)='Andrew', 'deleted user kept as ghost';
  assert exists (select 1 from expenses where id=e), 'expense survives';
  raise notice 'ALL_RPC_TESTS_PASSED';
end $$;
