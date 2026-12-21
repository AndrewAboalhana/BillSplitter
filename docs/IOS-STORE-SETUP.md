# iOS — owner setup for Pro + sign-in (App Store Connect, Google Cloud, Supabase)

Nothing here is code. Do it once; then every TestFlight build has Pro and both sign-ins.

## 1. Subscription (App Store Connect → Split → Monetization → Subscriptions)
- Subscription group **Split Pro**.
- Two auto-renewable products: **`split_pro_monthly`** (1 month) and **`split_pro_yearly`** (1 year). The ids must match `StoreKitBridge.swift`.
- Each: price (Egypt + others), display name/description (AR + EN), a review screenshot of the paywall.
- Introductory offer on each: **Free trial, 7 days**, new subscribers.
- Business → **Paid Apps Agreement** signed, bank + tax filled (purchases fail without it).

## 2. Server keys (Users and Access → Integrations → **In-App Purchase**)
- Generate an In-App Purchase key; download the `.p8` once; copy Key ID + Issuer ID.
- Supabase secrets (never in the repo):
  `supabase secrets set APPLE_IAP_KEY_ID=… APPLE_IAP_ISSUER_ID=… APPLE_BUNDLE_ID=com.aa.split APPLE_NOTIFY_SECRET=<long random>`
  and `APPLE_IAP_KEY_P8` = the whole `.p8` text (set it in the dashboard → Edge Functions → Secrets).
- Deploy: `supabase functions deploy verify-purchase apple-notifications`.
- App Store Connect → Split → App Information → **App Store Server Notifications**: Version 2, production AND sandbox URL
  `https://<project>.supabase.co/functions/v1/apple-notifications?secret=<APPLE_NOTIFY_SECRET>`.

## 3. Sign in with Apple
- Supabase → Authentication → Providers → **Apple**: enable; **Client IDs** = `com.aa.split` (native sign-in needs no secret key).

## 4. Google on iOS
- Google Cloud (same project as Android/Web) → Credentials → **Create OAuth client ID → iOS**, bundle id `com.aa.split`.
- GitHub secret **`GOOGLE_IOS_CLIENT_ID`** = that client id (`…apps.googleusercontent.com`).
- Supabase → Providers → Google → **Authorized Client IDs**: add the iOS client id next to the existing ones.

## 5. Test (TestFlight = sandbox)
- Buy with your Apple ID → Pro unlocks; Settings → Apple ID → Subscriptions shows Split Pro.
- Restore on a second device; cancel → Pro until the end; both sign-in buttons work.

## 6. Push notifications (Firebase Cloud Messaging → APNs)
- developer.apple.com → Keys → **+** → enable **Apple Push Notifications service (APNs)** → download the `.p8` once; note Key ID.
- Firebase console (same project as Android) → Project settings → **Add app → iOS**, bundle id `com.aa.split` → download `GoogleService-Info.plist`.
- Firebase → Project settings → **Cloud Messaging** → Apple app configuration → **APNs Authentication Key**: upload the `.p8`, Key ID, Team ID `L364DML9WR`.
- GitHub secret **`GOOGLE_SERVICE_INFO_PLIST_B64`** = base64 of the plist
  (PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("GoogleService-Info.plist"))`).
- Redeploy `send-push` (adds the iOS sound). Then run the TestFlight workflow; the app asks for permission after sign-in.
