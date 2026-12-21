-- Token counts are stored and summed per model for admins.
do $$
declare adm uuid := gen_random_uuid(); u uuid := gen_random_uuid(); j jsonb;
begin
  insert into auth.users (id, email, raw_user_meta_data) values (adm, 'adm-cost@x.com', '{}'), (u, 'u-cost@x.com', '{}');
  update profiles set is_admin = true where id = adm;
  perform log_scan_event(u, true, null, 7, 6000, 'dev-cost-1234567890', null, 'gemini-3.5-flash', 2000, 600);
  perform log_scan_event(u, true, null, 5, 4000, 'dev-cost-1234567890', null, 'gemini-3.5-flash', 1800, 400);
  perform set_config('request.jwt.claim.sub', adm::text, false);
  j := admin_scan_cost(30);
  assert (select (x ->> 'input')::int = 3800 and (x ->> 'output')::int = 1000 and (x ->> 'scans')::int = 2
          from jsonb_array_elements(j) x where x ->> 'model' = 'gemini-3.5-flash'), 'cost per model';
end $$;
