\set ON_ERROR_STOP on
insert into auth.users (id, email, raw_user_meta_data) values
 ('00000000-0000-0000-0000-00000000cc01','r@x.com','{}'),
 ('00000000-0000-0000-0000-00000000cc02','s@x.com','{}');
do $$
declare a uuid := '00000000-0000-0000-0000-00000000cc01'; b uuid := '00000000-0000-0000-0000-00000000cc02';
begin
  perform apply_play_purchase(a,'tok1','pro_monthly','active', now()+interval '30 days');
  assert is_pro(a), 'a is pro';
  assert purchase_owner('tok1')=a, 'owner';
  -- the same token cannot be claimed by another account
  begin perform apply_play_purchase(b,'tok1','pro_monthly','active', now()+interval '30 days'); assert false;
  exception when others then assert sqlerrm='token_owned_by_other', sqlerrm; end;
  assert not is_pro(b), 'b not pro';
  -- renewal updates the same row; cancel keeps access until expiry; revoke removes it
  perform apply_play_purchase(a,'tok1','pro_monthly','canceled', now()+interval '10 days');
  assert is_pro(a), 'canceled still pro until expiry';
  perform apply_play_purchase(a,'tok1','pro_monthly','revoked', now());
  assert not is_pro(a), 'revoked';
  -- a newer purchase wins over an old expired one
  perform apply_play_purchase(a,'tok2','pro_yearly','active', now()+interval '365 days');
  assert is_pro(a) and (select product_id from entitlements where user_id=a)='pro_yearly', 'new purchase wins';
  assert (select count(*) from entitlements where user_id=a)=1, 'one row';
end $$;
do $$ begin raise notice 'PURCHASES_TESTS_PASSED'; end $$;
