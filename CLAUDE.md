# Bill Splitter (قسّم الحساب) — Compose Multiplatform

Arabic-first, dark, RTL app: photograph a receipt → AI extracts items → add people → assign items → per-person totals (with service + VAT), plus accounts and shared groups (invite by code/link, name-only members, balances, settlements). Android + iOS from one Kotlin codebase. **Backend = Supabase** (`supabase/`): Postgres+RLS+RPCs, and the `scan-receipt` Edge Function that holds the AI key and enforces **3 scans/day (per account, per device, per IP≤10)**. The app never holds an AI key.

Owner: Andrew (senior Android dev). Replies to him: short, Egyptian Arabic OK, code/comments in English.

## Read first
- `.claude/skills/cmp-mvi/SKILL.md` — **how every feature is written** (MVI, layers, DI, expect/actual). Follow it for all code.
- `TASKS.md` — what's done / next. Update it at the end of every task.
- `docs/ARCHITECTURE.md`, `docs/PRD-live-v1.md`, `docs/BACKLOG.md`.

## Commands
```
./gradlew :shared:testAndroidHostTest      # unit tests (JVM)
./gradlew :androidApp:assembleDebug        # debug APK
./gradlew :androidApp:bundleRelease        # signed AAB (needs ANDROID_KEYSTORE_* env)
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64   # Kotlin/Native compile (macOS only; CI does it)
cd iosApp && xcodegen generate             # Xcode project is generated, never committed
```
No Mac? iOS builds run in GitHub Actions (`docs/RELEASE-IOS.md`).

## Architecture in 8 lines
- `shared/commonMain` holds everything; `androidMain`/`iosMain` hold only `actual`s + entry points; `androidApp` = Application/Activity shell; `iosApp` = Swift shell hosting `MainViewController()`.
- Per feature: `domain` (pure) → `data` → `presentation` (ViewModel/UiState/Intent/UiEffect/Screen).
- `BaseViewModel` = StateFlow state + Channel effects. Screens collect with `collectAsStateWithLifecycle` + `CollectEffects`.
- Shared bill state lives in `BillRepository` (in-memory `StateFlow`); ViewModels are root-scoped and must observe it, not copy it.
- Navigation: `AppNavigator` (back stack of `Route`) + `PlatformBackHandler`. Navigation 3 later (BACKLOG).
- DI: Koin, `di/AppModules.kt`; platform pieces via `platformModule`.
- Theme: `AppColors` ↔ `design/tokens.json`; one font, Readex Pro (receipt-only: Amiri, Aref Ruqaa, Lalezar). Never hard-code colors in features.
- Identity: `APP_ID` in `gradle.properties` + `BUNDLE_ID` in `iosApp/Config.xcconfig` (`scripts/set-app-id.sh`). Kotlin package `com.billsplitter.app` never changes.

## Rules
- **UI must match the Claude Design canvas "Split — New Identity" (https://claude.ai/artifact/EKaiMNPPCNW74htA7ab9Km) 1:1.** Go screen by screen against its artboard; never ship "palette only".
- **Every Kotlin file starts with a KDoc header** ending with `Created by Andrew Abo Alhana — AA`.
- **Every new/changed screen or design goes into the Figma file (`fPtSCW2N7lfOPZl6qvkKoi`) in the same task** — a task isn't done until the frame exists (AR; EN mirror when relevant) and TASKS.md lists its node id.
- Do not rewrite the prompt (reference copy `ReceiptPrompt.kt`, live copy `supabase/functions/scan-receipt/index.ts` - change both together) or the formulas in `CalculateSharesUseCase` without tests (they mirror the shipped PWA).
- Keep the AI-consent dialog before the first scan (Apple 5.1.2(i)). Never log or persist receipt images. Never put a service-role key or AI key in the app, repo or CI logs (only the public Supabase URL + anon key ship in the client).
- Common code must be KMP-pure (no `java.*`/`android.*`/`String.format`).
- Release 2 (branch `feat/rebrand-groups-supabase`) = v1 flow + accounts + groups + backend scan. Money in groups is integer cents (never Double). All group writes go through the SQL RPCs; reads rely on RLS. Recurring/scheduled group orders are still → `docs/BACKLOG.md`.
- The daily scan limits live in ONE place each: `scan_daily_limit()` / `scan_pro_daily_limit()`, which read `admin_settings` (dashboard «الأمان والتكلفة»; defaults 3 / 30).
- New dependency → `gradle/libs.versions.toml` first. Never bump all versions at once (`/bump-versions`).
- Secrets: never commit `.jks`, `.p8`, `play*.json`. CI secrets are listed in `docs/RELEASE-*.md`.
- **iOS gaps go to `docs/IOS-PENDING.md`** in the same task (Android ships first; the Apple account comes later). Code stays shared and must still compile for iOS.
- When something can't be verified in your environment (iOS, device camera), say so in `TASKS.md` instead of claiming it works.

## Slash commands
`/new-feature` · `/platform-api` · `/rebrand` · `/release-android` · `/release-ios` · `/bump-versions`

## Known unknowns (verify first on a real machine)
1. First Gradle sync: pinned versions in `libs.versions.toml` were chosen from research, not compiled. If sync fails, fix versions (Material3 CMP artifact `1.12.0-alpha03`, AGP KMP-library DSL).
2. FileKit camera launcher (`rememberCameraPickerLauncher`) API/permissions; fallback = gallery only.
3. `iosMain/ImageCompressor.ios.kt` is blind-written Kotlin/Native.
4. Test task name `:shared:testAndroidHostTest` (AGP 9 KMP library).
5. Default Gemini model `gemini-3.5-flash` is the Edge Function's `GEMINI_MODEL` secret/default (Google retires models; change the secret, no app update needed).
7. Firebase: `firebase-bom 34.0.0` + `google-services 4.4.3` chosen without compiling against AGP 9 — bump if sync fails.
6. Supabase: nothing deployed/verified yet (Edge Functions, auth settings); client Kotlin not compiled locally (CI only); iOS `PlatformShare`/deep links blind-written.
