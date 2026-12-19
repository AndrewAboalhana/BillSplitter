# Pro plan — "Receipt Studio" (planning only, no code until decisions below are closed)

Branch: `feat/pro` (from `feat/rebrand-groups-supabase`; not merged to master). Figma: Screens AR R5–R12 (see TASKS.md Phase 14).

## 1. What Pro is
Pro makes every bill a shareable keepsake, on ALL bills (solo and group), not only groups.
Proposed split (to confirm):
| | Free | Pro |
|---|---|---|
| Scan + split + groups + settle | yes | yes |
| Daily scans | 3/day | 3/day (decide: raise to 10?) |
| Groups you can join/create | 1 | unlimited |
| Share receipt | plain image, default theme | all themes, fonts, backgrounds, paper, stamp, watermark |
| Animation | none | stamp, confetti, snow, lanterns, sound/haptics |
| Memories gallery + year recap | no | yes |
| History | local | local (+ cloud sync later) |

## 2. Decisions needed (owner)
1. Free vs Pro split above (esp. 1 group on free, scan limit on Pro).
2. Price in EGP (monthly, yearly), free trial length. Placeholder: 49 EGP/mo, 7 days.
3. Seasonal themes (Christmas, Ramadan, Eid): included in Pro, or sold as one-off packs?
4. Is the Pro receipt a static PNG first (cheap) with animation only in-app, then video/GIF export later? (Exporting animated video from KMP needs per-platform encoders: MediaCodec / AVAssetWriter.)
5. Purchase requires a real account (not guest). Confirm.
6. Billing stack: RevenueCat (free until $2,500 monthly tracked revenue, then 1%) vs direct Google Play + App Store server APIs (no vendor fee, more work on both stores).

## 3. Technical plan (once decided)
- Entitlements live in Supabase: `entitlements(user_id, plan, expires_at, source, store_txn_id)`; RPC `is_pro()`; group-count limit enforced in the `create_group`/`join_group` RPCs (server side, not UI).
- Purchase -> store -> server verification (RevenueCat webhook or Play Developer API / App Store Server API in an Edge Function) -> writes `entitlements`. The client never decides Pro by itself.
- Client: `feature/pro` module (domain/data/presentation), expect/actual only for the store SDK; paywall screen; "Restore purchases".
- Receipt rendering: one Compose composable per theme, captured to bitmap for sharing (expect/actual for bitmap + share sheet).
- Themes as data (tokens + sticker sets + motion preset), so seasonal themes ship without app updates where possible.

## 4. Payment problems we should expect (Egypt)
1. Store billing is mandatory for digital features: Pro cannot be sold through InstaPay / Vodafone Cash / Fawry inside the app (store policy). Local wallets are only possible for a separate web checkout, and that is not allowed to be advertised in-app on iOS in Egypt (verify current policy before relying on it).
2. Many Egyptians have no international card. Google Play supports direct carrier billing for Vodafone Egypt and Etisalat Egypt (via TPAY/Bango), which helps Android a lot. iOS has no confirmed equivalent: verify what Apple payment methods Egyptian users actually have.
3. Merchant side: Google Play merchant registration is supported for Egypt (default currency EGP). Apple payout/tax set-up for an Egyptian individual vs company is NOT verified here.
4. Store cut: expect 15% to 30% off the top (Play subscriptions and Apple Small Business Program are 15%, otherwise higher). RevenueCat adds 1% above $2,500/month.
5. EGP price changes and devaluation: set local prices per country and review them regularly.
6. Taxes/legal: VAT on digital services, income tax, and whether you need a registered business to receive payouts. Needs an accountant before launch.
7. Subscription mechanics: grace period, account hold/billing retry, refunds and chargebacks must remove Pro correctly (handled by webhook/verification, with expiry dates, not a boolean).
8. Trial abuse: trials are per store account; second accounts/devices can re-trial. Accept some loss or tie to device id.
9. Guests/anonymous accounts: Pro must attach to a real account so "restore" and a new phone work.
10. Testing is hard: Play needs a release build on a testing track + license testers; iOS needs sandbox/TestFlight on a real device, and we have no Mac (CI only).
11. Store review: Apple requires a restore button, clear price/renewal text, and links to terms + privacy; Play needs the Data safety form updated.

## 5. Order of work (after decisions)
1. Entitlements schema + `is_pro()` + group-limit RPC + SQL tests.
2. Billing SDK integration + paywall + restore (Android first, internal testing track).
3. Receipt renderer + 3 themes + static share.
4. Customization (fonts, backgrounds, stamps, watermark) + animation presets.
5. Memories gallery + year recap.
6. iOS billing (blind-written, TestFlight to verify).
7. Remaining themes, EN mirror in Figma, store listing updates.

## Decisions locked (2026-12-06)
- Free: 3 bills/day (group or solo, same quota as scans), 1 group total (joined OR created, no difference), plain share, people names NOT saved in solo bills.
- Pro: save people names without a group ("saved people"), rich animated/themed receipt, memories, unlimited groups.
- Assumptions (user did not answer, change anytime): billing via RevenueCat; price 49 EGP/month + 7-day trial (placeholder); seasonal themes included in Pro; static PNG share first, video later.
- Suggestions pending user opinion: yearly plan (~399 EGP), Pro-only export (PDF/Excel), higher scan quota in Pro, group "recurring orders" in Pro, ad-free/no-limit history, family/friends sharing of one Pro (no).
