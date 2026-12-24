-- Word filter: refuses listed words (with accents, digits, separators), keeps ordinary names, never blocks sign-up or deletion.
do $$
declare a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); g uuid; ok boolean; t text;
begin
  foreach t in array array['Andrew', 'مريم', 'خولة', 'Scunthorpe', 'رحلة الساحل ٢٠٢٦', 'Dickson', 'Table 45', 'بيتزا'] loop
    assert text_allowed(t), 'ordinary name refused: ' || t;
  end loop;
  foreach t in array array['fuck', 'Mr FUCK!', 'sh1t', 'big_shit_2', 'شرموطة', 'شَرموط'] loop
    assert not text_allowed(t), 'listed word passed: ' || t;
  end loop;

  insert into auth.users (id, email, raw_user_meta_data) values (a, 'nf@x.com', '{"display_name":"fuck"}'), (b, 'nf2@x.com', '{"display_name":"Omar"}');
  assert (select display_name from profiles where id = a) = 'User', 'sign-up works, name replaced';

  perform set_config('request.jwt.claim.sub', b::text, false);
  begin perform update_profile('shit', null, null, null, false); ok := false;
  exception when others then ok := sqlerrm = 'name_not_allowed'; end;
  assert ok, 'profile name refused';
  begin perform update_profile('Omar', 'big_shit', null, null, false); ok := false;
  exception when others then ok := sqlerrm = 'name_not_allowed'; end;
  assert ok, 'username refused';
  begin perform create_group('fuck'); ok := false;
  exception when others then ok := sqlerrm = 'name_not_allowed'; end;
  assert ok, 'group name refused';

  -- An account whose old name is on the list can still be deleted while its history stays in the group.
  g := create_group('Trip');
  insert into group_members (group_id, user_id) values (g, a);
  alter table profiles disable trigger profiles_text;
  update profiles set display_name = 'fuck' where id = a;
  alter table profiles enable trigger profiles_text;
  delete from auth.users where id = a;
  assert not exists (select 1 from profiles where id = a), 'deletion is never blocked';
end $$;
