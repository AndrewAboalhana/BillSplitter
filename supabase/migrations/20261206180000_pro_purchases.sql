-- Google Play purchases. Written ONLY by the verify-purchase / play-rtdn Edge Functions (service role).
-- A purchase token is bound to the first user that proves it; another account can never reuse it.
create table public.purchases (
  token_hash text primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  product_id text not null,
  status text not null check (status in ('active','grace','canceled','expired','revoked')),
  expires_at timestamptz not null,
  updated_at timestamptz not null default now()
);
create index purchases_user_idx on public.purchases (user_id);
alter table public.purchases enable row level security;   -- no policies: service role only

-- entitlements keeps ONE row per user = the purchase with the latest expiry.
create or replace function public.apply_play_purchase(
  p_user uuid, p_token_hash text, p_product text, p_status text, p_expires timestamptz
) returns void language plpgsql security definer set search_path = public as $$
declare v_owner uuid; best public.purchases;
begin
  select user_id into v_owner from public.purchases where token_hash = p_token_hash;
  if v_owner is not null and v_owner <> p_user then raise exception 'token_owned_by_other'; end if;
  insert into public.purchases (token_hash, user_id, product_id, status, expires_at)
  values (p_token_hash, p_user, p_product, p_status, p_expires)
  on conflict (token_hash) do update
    set product_id = excluded.product_id, status = excluded.status, expires_at = excluded.expires_at, updated_at = now();

  select * into best from public.purchases where user_id = p_user order by (status in ('revoked','expired')), expires_at desc limit 1;
  insert into public.entitlements (user_id, product_id, status, expires_at, purchase_token_hash)
  values (p_user, best.product_id, best.status, best.expires_at, best.token_hash)
  on conflict (user_id) do update
    set product_id = excluded.product_id, status = excluded.status, expires_at = excluded.expires_at,
        purchase_token_hash = excluded.purchase_token_hash, updated_at = now();
end $$;

create or replace function public.purchase_owner(p_token_hash text) returns uuid
language sql stable security definer set search_path = public as $$
  select user_id from public.purchases where token_hash = p_token_hash
$$;

revoke all on function public.apply_play_purchase(uuid, text, text, text, timestamptz), public.purchase_owner(text)
  from public, anon, authenticated;
grant execute on function public.apply_play_purchase(uuid, text, text, text, timestamptz), public.purchase_owner(text) to service_role;
