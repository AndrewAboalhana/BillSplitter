---
name: cmp-release-android
description: Ship the Android app to Google Play (first publish or update). Use when asked to release, publish, upload to Play, bump version, prepare the store listing, or fix a Play rejection.
---

# Android release

Source of truth: `docs/RELEASE-ANDROID.md` (accounts, secrets, one-time setup) and `docs/STORE-LISTING.md` (texts), `docs/PRIVACY-POLICY.md`.

## Update release (everything already set up)
1. `./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug` must pass.
2. Update `CHANGELOG`/`TASKS.md`. Bump `VERSION_NAME` in `gradle.properties` (versionCode comes from CI run number).
3. `git tag vX.Y.Z && git push --tags` → `.github/workflows/android-release.yml` builds the signed AAB and uploads to the **internal** track.
4. Smoke test the internal build on a real device (scan with a real key, full flow).
5. `bundle exec fastlane android promote track:closed|open|production`.

## First publish
Follow the checklist in `docs/RELEASE-ANDROID.md` §First publish. Hard gates: personal developer accounts need a **closed test with 12+ testers for 14 days** before production; privacy policy URL; Data safety form; content rating; target API 36.

## Never
- Commit keystores/JSON keys. Change `APP_ID` after the first upload.
