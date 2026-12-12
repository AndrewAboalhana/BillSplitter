# Pro — owner setup checklist (Google Play, Android first)

Nothing here can be done by code. Tick in order.

## 1. Google Cloud
- [ ] New project (e.g. `bill-splitter-billing`); enable **Google Play Android Developer API** and **Cloud Pub/Sub API**.
- [ ] Service account `play-billing` with roles **Pub/Sub Editor** + **Monitoring Viewer**; create a **JSON key** (never commit it).

## 2. Play Console
- [ ] Users and permissions → invite the service account email; permissions: View app information, View financial data, Manage orders and subscriptions; wait until **Active**.
- [ ] Upload a build containing the `BILLING` permission to Internal testing (same package as the one you test).
- [ ] Monetize → Subscriptions → create **one** subscription `split_pro` with two base plans: `monthly` (auto-renew 1 month) and `yearly` (auto-renew 1 year, priced below 12× monthly — the paywall shows the saving). Add a 7-day free-trial offer on each (eligibility: new customers). **Activate** both base plans.
- [ ] License testing → add your Gmail.
- [ ] Complete the **trader status** declaration (banner in Play Console).

## 3. Supabase
- [ ] `supabase db push` (migrations 20261206150000 … 20261206180000).
- [ ] Secrets: `GOOGLE_SERVICE_ACCOUNT_B64` (base64 of the JSON key; or `GOOGLE_SERVICE_ACCOUNT_JSON`), `PLAY_PACKAGE_NAME` (= `com.aa.split`), `RTDN_SECRET` (long random string).
- [ ] Deploy: `supabase functions deploy verify-purchase play-rtdn scan-receipt` (play-rtdn has `verify_jwt = false` in `config.toml`).

## 4. Real-time notifications
- [ ] Pub/Sub topic `play-rtdn`; grant **Publisher** to `google-play-developer-notifications@system.gserviceaccount.com`.
- [ ] Push subscription → `https://<project>.supabase.co/functions/v1/play-rtdn?secret=<RTDN_SECRET>`.
- [ ] Play Console → Monetization setup → Enable real-time notifications → topic `projects/<id>/topics/play-rtdn`, subscription notifications; send the test notification (function answers 200).

## 5. End-to-end test (needs a real device + Internal testing)
- [ ] Buy as a license tester → Pro unlocks → entitlement row exists.
- [ ] Cancel in Play → Pro stays until expiry; let it expire → groups beyond the first become read-only, saved names blurred.
- [ ] Refund → Pro removed (voided notification).
- [ ] Try the same purchase token from a second account → 403.
