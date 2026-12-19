-- DEV ONLY: make your own account Pro without paying. Run in Supabase Dashboard > SQL Editor (runs as owner).
-- 1) Put your email below. 2) Run. 3) In the app: Settings -> pull to reopen / restart the app.
-- To undo: run the second statement.

insert into public.entitlements (user_id, product_id, status, expires_at, purchase_token_hash)
select id, 'pro_monthly', 'active', now() + interval '1 year', 'manual-dev-grant'
from auth.users where email = 'YOUR_EMAIL@example.com'
on conflict (user_id) do update
  set status = 'active', expires_at = excluded.expires_at, product_id = excluded.product_id,
      purchase_token_hash = excluded.purchase_token_hash, updated_at = now();

-- Undo (lets you test the free plan / expired state):
-- update public.entitlements set expires_at = now() - interval '1 day', status = 'expired'
--   where user_id = (select id from auth.users where email = 'YOUR_EMAIL@example.com');
