-- save_receipt_memory accepts a ~4 KB style (signature) and still rejects > 6 KB.
do $$
declare p uuid := gen_random_uuid(); big text := repeat('1,2 ', 900); huge text := repeat('1,2 ', 2000);
begin
  insert into auth.users (id, email, raw_user_meta_data) values (p, 'sig@x.com', '{}');
  insert into entitlements values (p,'split_pro','active', now()+interval '30 days','hx1', now());
  perform set_config('request.jwt.claim.sub', p::text, false);
  perform save_receipt_memory('sig', 'default', jsonb_build_object('signature', big), '{"lines":[]}'::jsonb, '');
  begin
    perform save_receipt_memory('sig2', 'default', jsonb_build_object('signature', huge), '{"lines":[]}'::jsonb, '');
    assert false, 'expected too_large';
  exception when others then assert sqlerrm = 'too_large', sqlerrm; end;
end $$;
