# Split Admin (dashboard)

React + Vite + supabase-js. Design: Claude Design canvas "Split Admin dashboard"
(https://claude.ai/artifact/8P5fay3rXL3uoNLHXLTxzE) — every page mirrors one artboard. Spec: `docs/ADMIN-DASHBOARD.md`.

## Security
- Only the public Supabase URL + **anon key** ship here (same as the app). Never a service-role key.
- Access is decided on the server: every RPC calls `assert_admin()` (`profiles.is_admin`). Every write is in `admin_audit`.

## Run locally
```
cd admin
cp .env.example .env.local      # fill VITE_SUPABASE_ANON_KEY (the same anon key the app uses)
npm ci
npm run dev                      # http://localhost:5173
VITE_MOCK=1 npm run dev          # design review with sample data, no backend
```

## One-time Supabase setup
1. `supabase db push --remote` (migrations `..._admin.sql`, and `..._admin_pro.sql` on the Pro branch).
2. Make yourself admin (SQL editor):
   `update profiles set is_admin = true where id = (select id from auth.users where email = 'you@example.com');`
3. Authentication → URL Configuration → Redirect URLs: add the dashboard URL (e.g. `http://localhost:5173` and the hosted one).

## Host it (static site)
Any static host works (Vercel, Netlify, Cloudflare Pages): root `admin`, build `npm run build`, output `dist`,
env vars `VITE_SUPABASE_URL` + `VITE_SUPABASE_ANON_KEY`. Add the site URL to Supabase redirect URLs.

Created by Andrew Abo Alhana — AA
