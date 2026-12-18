-- app_config: seeded, readable by anon, not writable by anon/authenticated.
do $$
begin
  assert (select count(*) from app_config) = 2, 'two platforms seeded';
  assert (select min_version from app_config where platform = 'android') = 1, 'android min 1';
  assert not has_table_privilege('anon', 'public.app_config', 'UPDATE'), 'anon cannot update';
  assert has_table_privilege('anon', 'public.app_config', 'SELECT'), 'anon can read';
end $$;
