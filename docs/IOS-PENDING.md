# iOS — pending until the Apple Developer account

Owner rule: Android ships first. Code stays shared and must compile for iOS (CI `ios-compile`), but anything that
needs the Apple account, a Mac or an Apple key goes here. Add to this list in the same task that creates the gap.

## Account & store (when the account is bought)
- [ ] Apple Developer Program enrolment; Team ID.
- [ ] App ID = `BUNDLE_ID` in `iosApp/Config.xcconfig` (run `scripts/set-app-id.sh` if it changes).
- [ ] App Store Connect app record; App Store Connect API key (.p8 + Key ID + Issuer ID) → GitHub secrets (`docs/RELEASE-IOS.md`).
- [ ] Private repo for fastlane match certificates; run `ios-setup-signing.yml`.
- [ ] TestFlight internal testing; store screenshots/listing.

## Push notifications (phase A3/A4)
- [ ] Enable **Push Notifications** capability on the App ID.
- [ ] Create APNs auth key (.p8) → upload to Firebase › Project settings › Cloud Messaging (Key ID + Team ID). Never commit it.
- [ ] Firebase: add the iOS app (bundle id) → download `GoogleService-Info.plist` → `iosApp/` (+ reference in `project.yml`).
- [ ] `project.yml`: `aps-environment` entitlement, Background Modes › Remote notifications, FirebaseMessaging via SPM.
- [ ] Swift shell: `FirebaseApp.configure()`, ask notification permission, `Messaging.messaging().token` → hand to Kotlin
      (`PushTokenSource` with platform = "ios"; today iOS uses `NoPushTokenSource`, so nothing is registered).
- [ ] Tap on a push → open the group (data key `group_id`), same as Android.

## Already blind-written for iOS (verify on a device via TestFlight)
- [ ] `ImageCompressor.ios.kt`, `PlatformShare`, deep links (`billsplitter://join`), `HardwareId` (identifierForVendor).
