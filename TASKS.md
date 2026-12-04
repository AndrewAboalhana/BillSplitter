# TASKS

Legend: ✅ done · 🔲 todo · ⚠️ done but unverified (needs a real build/device) · 👤 needs the owner

## Phase 0 — First build (do this first)
- ✅ Open in Android Studio (latest stable), JDK 17, Gradle sync. Fixed: compileSdk 36→37, `@Preview` import, `val spin filesby` typo, Ktor `response.isSuccess()` → `response.status.isSuccess()`.
- ✅ `./gradlew :shared:testAndroidHostTest` green.
- ✅ `./gradlew :androidApp:assembleDebug` green (APK builds).
- 🔲 `./gradlew :androidApp:installDebug` → full flow on a device with a real key (camera + gallery + manual).
- 🔲 Push to GitHub → `CI` workflow green (includes iOS compile).

## Phase 1 — Code (live v1)
- ✅ Core: BaseViewModel, effects, theme (Cairo, RTL, tokens), components, navigator, Ktor client
- ✅ Bill domain + use cases (+ tests for the formulas)
- ✅ Scan (Gemini + OpenAI, tolerant JSON parsing, consent dialog, manual entry, editable items/rates)
- ✅ People · Assign · Summary · Settings
- ⚠️ iOS: `ImageCompressor.ios.kt`, `KeyValueStore.ios.kt`, Swift shell (written without a Mac)
- ⚠️ FileKit camera/gallery launchers
- ✅ Logo, splash, home screen, app icon (from Figma "Brand & flow"). 🔲 final brand artwork after rebrand
- 🔲 Arabic string resources (currently inline in screens) — only if localizing

## Phase 2 — Publish Android
- ✅ Choose final `APP_ID` → set to `com.aa.splitter`, app name → `split`
- 👤 Play Console account ($25) + create app (Play App Signing ON)
- 🔲 `scripts/gen-keystore.sh` → GitHub secrets (docs/RELEASE-ANDROID.md)
- 🔲 Host `docs/PRIVACY-POLICY.md` (GitHub Pages) → URL
- 🔲 Store listing (docs/STORE-LISTING.md), screenshots (≥2 phone), feature graphic 1024×500, Data safety, content rating
- 🔲 Tag `v1.0.0` → internal track → closed test with 12+ testers → wait 14 days → production

## Phase 3 — Publish iOS
- 👤 Apple Developer Program ($99/yr) → create App ID + App Store Connect app record (manual)
- 🔲 App Store Connect API key + private `match` repo → GitHub secrets (docs/RELEASE-IOS.md)
- 🔲 Run `iOS setup signing` once → tag → TestFlight
- 🔲 Screenshots (6.9" & 6.5"), revieotes with demo API key, privacy "nutrition labels"
- 🔲 Interim without account: `iOS unsigned IPA` workflow + AltStore

## Phase 4 — Design & rebrand (after launch)
- ✅ Figma design system (tokens, text styles, 7 atoms + 13 molecules) + 11 screens built from instances (design/FIGMA.md). 🔲 publish as library when moving to a Professional team; new UI after launch
- 🔲 Rebrand via `/rebrand`

## Backlog → docs/BACKLOG.md
Group/recurring orders · Navigation 3 · Keystore/Keychain for API keys · share summary as image/text · history · localization · analytics (opt-in)

- [x] UI parity: align Compose `StepScaffold` (header+circle stepper+bottom nav), item/person/assign/summary cards, settings bottom sheet and backdrop glow with the web-accurate Figma (design/FIGMA.md). Done — every screen has `@Preview`s; verify on a real build.
