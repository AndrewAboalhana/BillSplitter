# Release — iOS (no Mac needed)

Everything runs on GitHub Actions macOS runners. Local Mac optional.

## Decision: do you have an Apple Developer account?
- **Not yet** → run workflow **iOS unsigned IPA** (Actions tab). Artifact `BillSplitter-unsigned-ipa`; install via AltStore/Sideloadly with a free Apple ID (7-day signing). Good for testing before paying.
- **Yes ($99/yr, developer.apple.com/programs)** → one-time setup below.

## One-time setup (paid account)
1. **App id**: same `APP_ID` as Android (`scripts/set-app-id.sh`). Bundle ID is permanent.
2. developer.apple.com → Identifiers → register the explicit App ID.
3. appstoreconnect.apple.com → Apps → **+ New App** (manual, API can't create it): name, language Arabic, bundle id, SKU.
4. App Store Connect → Users and Access → Integrations → **API key** (App Manager role). Download the `.p8` once. GitHub secrets: `ASC_KEY_ID`, `ASC_ISSUER_ID`, `ASC_KEY_P8` (paste file text), `APPLE_TEAM_ID` (Membership page).
5. Create an **empty private GitHub repo** for certificates (e.g. `bill-splitter-certs`). Secrets: `MATCH_GIT_URL` (https URL), `MATCH_PASSWORD` (any strong passphrase), `MATCH_GIT_BASIC_AUTHORIZATION` = `base64("username:personal_access_token")` with repo scope.
6. Repo variable `APP_ID`.
7. Run workflow **iOS setup signing (run once)** → creates distribution cert + App Store profile into the match repo.

## Every release
`git tag vX.Y.Z && git push --tags` → **iOS release (TestFlight)** → build appears in TestFlight after Apple processes it (~10–30 min). Add testers in App Store Connect → TestFlight. Then submit a build for review from the App Store Connect page.

## Turning on the widgets (once, after the App Store review is over)
The Home / lock screen widgets, and urgent notifications that get through Focus, are built only with the GitHub variable `IOS_HOME=YES` (`iosApp/home-widget.yml`). Until then the app builds exactly as before. Before setting it, in developer.apple.com › Identifiers (`com.aa.split` = your `APP_ID`):
1. **App Groups** › + › `group.com.aa.split`.
2. **App IDs** › + › App › explicit `com.aa.split.home` (name "Split widgets") › tick **App Groups** › Configure › choose the group.
3. **App IDs** › `com.aa.split` › tick **App Groups** (same group) and **Time Sensitive Notifications** › Save. Apple warns that profiles become invalid: expected.
4. App Store Connect needs nothing: the widget ships inside the app.
5. GitHub › Settings › Variables › `IOS_HOME` = `YES`.
6. Run **iOS setup signing (run once)** again: it makes the widget's profile and renews the app's.
7. Run **iOS release (TestFlight)**.
To go back: set `IOS_HOME` to `NO` (steps 1–3 can stay).
iOS can't hide a widget from its gallery the way Android does: turn this on together with the `home_*` switches.

## App Store review
Everything to paste, the privacy and age answers, review notes and the pre-submit checklist: **`docs/APP-STORE.md`**.
Permission texts are in `iosApp/iosApp/{en,ar}.lproj/InfoPlist.strings`; the privacy manifest is `iosApp/iosApp/PrivacyInfo.xcprivacy` (change it together with the policy).

## Debugging without a Mac
- Build log lives in the Actions run; the usual failures: Gradle framework step (`embedAndSignAppleFrameworkForXcode`), signing mismatch (re-run setup signing), Xcode/SDK version (the workflow uses `latest-stable`; Apple requires the current SDK for uploads).
- Kotlin iOS code was written blind: first TestFlight build must verify camera, gallery, scan, settings persistence.
