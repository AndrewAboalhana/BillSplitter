# Split Admin — dashboard spec (v1, before launch)

Goal: run Split after release without the Supabase SQL editor. Arabic-first (RTL), dark, same identity as the app (`design/tokens.json`, Readex Pro). Desktop web, 1440 wide; usable down to tablet.

Figma: page **"Admin Dashboard"** in `fPtSCW2N7lfOPZl6qvkKoi` (node ids in `TASKS.md`).

## Security (non-negotiable)
- Sign-in with the same Supabase Auth (Google / email). Access only if `profiles.is_admin = true` (new column, set by hand once).
- The browser holds **only the anon key**. Every admin read/write is a `security definer` RPC that starts with `perform public.assert_admin();` (raises unless the caller is admin). No service-role key in the dashboard, ever.
- Every admin write is logged in `admin_audit(admin_id, action, target, payload, at)`; the log is read-only in the UI.
- Roles (later): `owner` (all), `support` (users + feedback, no flags/campaigns).

## Pages and features

### 1. Overview (home)
- KPI tiles: total users, new today / 7d, DAU / WAU / MAU (from `last_seen_at`), scans today (vs daily cap), groups, Pro subscribers (pro build), MRR estimate.
- Charts: new users per day (30d), scans per day (30d, split ok / failed / limited), active groups per week.
- Funnel: install → sign-in → first scan → first split saved → first group.
- Alerts strip: scan error rate > 10% (last hour), push failures, anything with `banner` active, flags that are OFF.

### 2. Users
- Search by email / name / id; filters: Pro, banned, has groups, platform, app version, joined between.
- Table: name, email, joined, last seen, platform + version, scans (7d), groups, Pro status.
- User drawer: profile, scan usage history, groups (with roles), bill history count, devices (push tokens), purchases, notifications sent.
- Actions: ban / unban (reason required), reset today's scan count, grant Pro for N days (pro build), send a direct push (→ campaign with `user_ids`), copy id.

### 3. Scans & AI
- Today / 7d / 30d: scans, success rate, limit hits (account / device / IP), avg items per receipt, avg latency.
- Breakdown by platform, version, hour of day.
- Top IPs and devices by usage (abuse watch) with one-click ban of the account.
- Daily limit (free / Pro) shown read-only with where it lives (`scan_daily_limit()`), editable later.

### 4. Groups
- Counts: groups, members per group (distribution), expenses per week, settlements, total money moved (integer cents).
- Table of groups: name, owner, members, last activity, expenses; open → members + recent expenses (read-only).
- Limit-hit counter (`group_limit` errors) — tells you when to raise the free limit.

### 5. Campaigns (push)
- List: title, audience, platforms, send at, repeat, status (scheduled / sent / paused), sent count.
- Composer: AR + EN title/body with live phone preview, route picker (home / scan / groups / history / pro / settings), audience (all / free / pro), platforms, specific users, send now or schedule, repeat (none / daily / weekly). Test send to myself.
- Pause / resume / duplicate.

### 6. Offers
- Table of offers with targeting chips (audience, platform, language, version range, users) and active window.
- Editor: shop name, AR/EN title + subtitle, starts at, targeting, preview card as it appears on Home.

### 7. App control
- Feature flags (toggles): scan, groups, offers, pro — with "who is affected" note and confirm dialog.
- Banner: AR/EN text, kind (info / warning), until; live preview of the Home banner; clear.
- Force update: min version, latest version, store URL; shows how many active users are below each.
- Support email, store URL.

### 8. Feedback & crashes
- Feedback inbox (later: in-app form → `feedback` table; v1 mail goes to support_email).
- Crash-free users % and top crashes: link-out to Firebase Crashlytics (not re-implemented).

### 9. Pro & revenue (pro build only)
- Active subscribers by plan (monthly / yearly), trials, conversions trial → paid, churn, MRR, renewals due in 7 days.
- Purchases table (from `purchases` / `entitlements`, fed by `verify-purchase` + RTDN).

### 10. Backups & audit
- Last backup run (GitHub Actions status via a stored webhook result), link to artifacts.
- Admin audit log.

## Analytics — what we measure and from where
| Metric | Source |
|---|---|
| Users, new users | `profiles.created_at` |
| DAU/WAU/MAU, platform, version | new `profiles.last_seen_at / platform / app_version` (updated by a tiny `touch_session(p_platform, p_version)` RPC on app open) |
| Scans, limit hits, latency, errors | `scan_usage` + new `scan_events(user_id, device, ok, error, items, ms, at)` written by `scan-receipt` (no images, no receipt text) |
| Groups, expenses, money | `groups`, `group_members`, `expenses`, `settlements` |
| Bill history | `bill_history` (count only) |
| Push | `campaigns.sent_at` + new `campaign_sends(campaign_id, user_id, ok)` |
| Pro | `entitlements`, `purchases` |
| Funnel steps | derived from the tables above |
| Crashes | Firebase Crashlytics (link-out) |

All aggregates come from admin RPCs (`admin_overview()`, `admin_users(p_query, p_filters, p_page)`, `admin_scan_stats(p_days)`, …) so heavy queries stay in Postgres.

## Stack (proposal — to confirm)
- Web app: **Compose Multiplatform Web (wasm)** reusing the app theme, or a small React + supabase-js app (faster charts). Hosted on GitHub Pages / Vercel.
- Data: supabase-js / Ktor with the user's session; only admin RPCs.

## Build order
1. DB: `is_admin`, `assert_admin()`, `admin_audit`, `last_seen_at` + `touch_session`, `scan_events`, admin RPCs + SQL tests.
2. App: call `touch_session` on open; `scan-receipt` writes `scan_events`.
3. Dashboard: Overview → App control → Campaigns → Users → Scans → Offers → Groups → Pro.

Created by Andrew Abo Alhana — AA
