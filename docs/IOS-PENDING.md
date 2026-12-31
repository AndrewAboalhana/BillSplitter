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

## Done in code (2026-12-21) — owner setup still needed
- StoreKit 2 (`StoreKitBridge.swift` + `PlatformBilling.ios.kt`), server check through the App Store Server API (`_shared/apple.ts`, `verify-purchase` with `apple:<transactionId>`), App Store Server Notifications v2 (`apple-notifications`).
- Sign in with Apple + Google (`SocialBridge.swift`, GoogleSignIn SPM, `iosApp.entitlements`). Google shows only when the `GOOGLE_IOS_CLIENT_ID` secret is set.
- Not verified on a device yet (blind-written Swift; first TestFlight build must test buy / restore / both sign-ins).

## Pro subscription (StoreKit) — original notes
- [ ] App Store Connect: auto-renewable subscription group "Split Pro" + product (monthly + yearly, mirroring Play `split_pro`), 7-day free trial intro offer.
- [ ] `PlatformBilling.ios.kt`: implement StoreKit 2 via a Swift bridge (load product, purchase, restore, manage URL). Today it returns "no product", so the paywall shows "not available on your device".
- [ ] Server: App Store receipt / StoreKit 2 JWS verification in `verify-purchase` + App Store Server Notifications v2 endpoint (Android uses `play-rtdn`).
- [ ] Receipt Studio PNG share on iOS (`PlatformShare.shareImage`) — verify on a device.

## Google & Apple sign-in
- [ ] Apple: enable **Sign in with Apple** on the App ID; add the capability to `project.yml`; Supabase › Auth › Providers › Apple: add the bundle id as Client ID (native flow needs no secret).
- [ ] Google: create an **iOS** OAuth client (bundle id) in the same Google Cloud project; add its reversed client id as a URL scheme; GoogleSignIn via SPM; add the iOS client id to Supabase Google provider "Authorized Client IDs".
- [ ] Swift shell: register `IosSocialBridge.sha256Hex` (CryptoKit), `.google` (GIDSignIn with nonce → idToken, name) and `.apple` (ASAuthorizationAppleIDRequest with nonce → identityToken, fullName); call back "cancelled" on user cancel. Buttons appear automatically once set.
- [ ] App Store 4.8: Apple sign-in must be offered whenever Google is (both register together).

## Already blind-written for iOS (verify on a device via TestFlight)
- [ ] `ImageCompressor.ios.kt`, `PlatformShare`, deep links (`billsplitter://join`), `HardwareId` (identifierForVendor).

## Profile v2
- [ ] Verify on TestFlight: profile photo picker (FileKit) + upload, share-card PNG (`PlatformShare.shareImage`), `billsplitter://u/<name>` deep link (scheme already registered for `join`; host-agnostic on iOS).

## Security (Keychain + DeviceCheck)
- [ ] Session tokens move from NSUserDefaults to the Keychain on first launch (`SecurityBridge.swift`) — verify sign-in survives the update.
- [ ] DeviceCheck: Apple Developer › Keys › a key with **DeviceCheck** enabled → Supabase secrets `APPLE_DC_KEY_ID`, `APPLE_DC_KEY_P8`, `APPLE_TEAM_ID` (L364DML9WR). Without them iOS scans log `dc_not_configured` (allowed until INTEGRITY_MODE=enforce).

## Recap «قسمتك»
- [ ] Verify on TestFlight: story share image (`PlatformShare.shareImage`, 1080×1920), foil/tear animation smoothness, close button under the Dynamic Island.

## Item editor sheet
- [ ] TestFlight: `ItemEditorSheet` with the keyboard open (fields and "save" stay reachable).

## App Review readiness (feat/ios-review)
- [ ] 👤 Key with **Sign in with Apple** → Supabase secrets `APPLE_SIWA_KEY_ID`, `APPLE_SIWA_KEY_P8`; deploy `delete-account`.
- [ ] TestFlight: delete an account made with Apple → Apple sheet appears once, account is deleted, Split is gone from iPhone Settings › Apple Account › Sign in with Apple.
- [ ] TestFlight: Apple logo shows on the Apple button; camera/photos prompts follow the phone language; paywall text under the button.

## Group summary + insights (feat/analysis)
- [ ] TestFlight: chart on «تحليلك» (day 1 on the right in Arabic, left in English), amounts with the currency after them, both themes.

## «بيتنا» (feat/analysis)
- [ ] 👤 Turn on widgets + Time Sensitive: `docs/RELEASE-IOS.md` "Turning on the widgets". Until then an urgent push arrives as a normal one.
- [ ] TestFlight, widgets (iOS 17+): add each size and the two lock-screen ones; tick an item with the app closed → it reaches the others; «دفعتها» opens the amount; a push from someone else updates the widget; Arabic app on an English iPhone.
- [ ] TestFlight, notification buttons: press each with the app closed and the phone locked (asks for Face ID), and offline (the reason comes back).
- [ ] TestFlight, «قولها»: Egyptian Arabic. Which locale the iPhone really offers (ar-EG or ar-SA), and that other sound comes back after it.
- [ ] TestFlight: photo of a new item from the camera and from the library.
- [ ] 👤 App Privacy / policy: speech is processed by Apple and not kept by us; add one line before the feature opens.
