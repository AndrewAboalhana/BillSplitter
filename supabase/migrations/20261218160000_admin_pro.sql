-- Admin dashboard, Pro build only: subscription stats + grant Pro by hand (logged).
-- Created by Andrew Abo Alhana — AA

create or replace function public.admin_pro_stats() returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform assert_admin();
  return jsonb_build_object(
    'active', (select count(*) from entitlements where status in ('active', 'grace') and expires_at > now()),
    'granted', (select count(*) from entitlements where product_id = 'admin_grant' and expires_at > now()),
    'canceled_30d', (select count(*) from entitlements where status in ('canceled', 'expired', 'revoked') and updated_at >= now() - interval '30 days'),
    'renew_7d', (select count(*) from entitlements where status = 'active' and expires_at between now() and now() + interval '7 days'),
    'new_12w', (select coalesce(jsonb_agg(jsonb_build_object('week', w, 'n', n) order by w), '[]') from
       (select date_trunc('week', min(updated_at))::date w, count(*) n from purchases where updated_at >= now() - interval '12 weeks' group by user_id) x),
    'recent', (select coalesce(jsonb_agg(row_to_json(r)), '[]') from (
       select e.user_id, p.display_name, e.product_id, e.status, e.expires_at, e.updated_at
       from entitlements e left join profiles p on p.id = e.user_id order by e.updated_at desc limit 50) r));
end $$;

create or replace function public.admin_grant_pro(p_user uuid, p_days int) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform assert_admin();
  if p_days is null or p_days < 1 or p_days > 366 then raise exception 'bad_days'; end if;
  insert into entitlements (user_id, product_id, status, expires_at, purchase_token_hash)
  values (p_user, 'admin_grant', 'active', now() + make_interval(days => p_days), 'admin:' || auth.uid())
  on conflict (user_id) do update set
    status = 'active',
    expires_at = greatest(entitlements.expires_at, now()) + make_interval(days => p_days),
    updated_at = now();
  perform admin_log('grant_pro', p_user::text, jsonb_build_object('days', p_days));
end $$;

revoke all on function public.admin_pro_stats(), public.admin_grant_pro(uuid, int) from public, anon;
grant execute on function public.admin_pro_stats(), public.admin_grant_pro(uuid, int) to authenticated;
