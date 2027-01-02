# Release — Android (Google Play)

## One-time setup
1. **Developer account**: play.google.com/console ($25 once). Personal accounts created recently must run a **closed test with ≥12 testers for 14 continuous days** before applying for production. Start recruiting testers on day 1 (friends/colleagues; they join via a Google Group or email list).
2. **App id**: `scripts/set-app-id.sh com.yourco.billsplitter` (permanent). Set GitHub repo *variable* `APP_ID` to the same value.
3. **Create the app** in Play Console (Arabic default language, App, Free). Keep **Play App Signing** on.
4. **Upload keystore**: `scripts/gen-keystore.sh` → back it up. GitHub *secrets*: `ANDROID_KEYSTORE_BASE64` (`base64 -w0 upload-keystore.jks`), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
5. **Play API access**: Console → Setup → API access → create service account (Google Cloud), grant "Release manager" on the app → JSON key → GitHub secret `PLAY_SERVICE_ACCOUNT_JSON`.
6. **The first AAB must be uploaded manually** in the Console (Play requires it before the API works): run `./gradlew :androidApp:bundleRelease` with the keystore env vars, or download the `aab` artifact from the first `android-release` run, upload it to Internal testing.

## Store forms (Console → Policy and programs)
- **App content**: privacy policy URL (host `PRIVACY-POLICY.md` via GitHub Pages), Ads: No, App access: all functionality available without login (note: needs the user's own AI key), Content rating questionnaire (utilities, no UGC → Everyone), Target audience 18+ (simplest), News app: No.
- **Data safety**: collects *Photos* (receipt image) — **shared** with a third party (Google/OpenAI) at the user's request, **not stored** by us, optional (the user can enter items manually), transmitted encrypted (HTTPS); no data collected otherwise. API keys stay on-device. Declare "Data deletion: not applicable, no account".
- Store listing text: `STORE-LISTING.md`. Assets: icon 512 (`store-assets/play-icon-512.png` is a placeholder), feature graphic 1024×500, ≥2 phone screenshots (16:9 or 9:16, min 320px).
- **Target API 36**, 16 KB page size: nothing to do for this stack (no native libs), but keep AGP/NDK-free.

## Every release
`git tag vX.Y.Z && git push --tags` → internal track (workflow `Android release`) → test → `bundle exec fastlane android promote track:closed` (or `open` / `production`).

## First publish timeline
Day 0: internal upload + store forms → Day 0–1: closed test with 12+ testers opted-in → Day 14: apply for production in Console → review (can take days) → live.

## Common rejections
Missing privacy policy / Data-safety mismatch (declare the photo sharing); permissions rationale (we only use camera through the picker and INTERNET); metadata mentioning other brands.

## App integrity (anti-abuse for scan-receipt)
- GitHub secret `PLAY_CLOUD_PROJECT` = the Google Cloud **project number** (not id) linked in Play Console › App integrity. Public value; blank turns the proof off.
- Play Console › App integrity › Play Integrity API: link that Cloud project. Google Cloud: enable "Google Play Integrity API" and give the service account in `GOOGLE_SERVICE_ACCOUNT_*` access (same SA as purchases).
- Supabase secret `INTEGRITY_MODE`: `log` (default — check and log only) → watch `scan-receipt` logs for a few days → `enforce`.

## Confirm-email link
Supabase › Authentication › URL Configuration › **Site URL** = `https://andrewaboalhana.github.io/BillSplitter/confirmed.html` (the default is `http://localhost:3000`, which shows an error after the account is confirmed). Keep the dashboard's address under **Redirect URLs**.
