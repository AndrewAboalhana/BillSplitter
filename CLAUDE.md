# Bill Splitter (قسّم الحساب) — Compose Multiplatform

Arabic-first, dark, RTL app: photograph a receipt → AI extracts items → add people → assign items → per-person totals (with service + VAT). Android + iOS from one Kotlin codebase. **No backend**: the user's own Gemini/OpenAI key calls the AI directly from the device.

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
- Theme: `AppColors` ↔ `design/tokens.json`; one font, Cairo. Never hard-code colors in features.
- Identity: `APP_ID` in `gradle.properties` + `BUNDLE_ID` in `iosApp/Config.xcconfig` (`scripts/set-app-id.sh`). Kotlin package `com.billsplitter.app` never changes.

## Rules
- Do not rewrite the prompt in `ReceiptPrompt.kt` or the formulas in `CalculateSharesUseCase` without tests (they mirror the shipped PWA).
- Keep the AI-consent dialog before the first scan (Apple 5.1.2(i)). Never log or persist receipt images or API keys.
- Common code must be KMP-pure (no `java.*`/`android.*`/`String.format`).
- Live v1 = scan, people, assign, summary, settings. **Group/recurring orders are NOT in v1** → `docs/BACKLOG.md`.
- New dependency → `gradle/libs.versions.toml` first. Never bump all versions at once (`/bump-versions`).
- Secrets: never commit `.jks`, `.p8`, `play*.json`. CI secrets are listed in `docs/RELEASE-*.md`.
- When something can't be verified in your environment (iOS, device camera), say so in `TASKS.md` instead of claiming it works.

## Slash commands
`/new-feature` · `/platform-api` · `/rebrand` · `/release-android` · `/release-ios` · `/bump-versions`

## Known unknowns (verify first on a real machine)
1. First Gradle sync: pinned versions in `libs.versions.toml` were chosen from research, not compiled. If sync fails, fix versions (Material3 CMP artifact `1.12.0-alpha03`, AGP KMP-library DSL).
2. FileKit camera launcher (`rememberCameraPickerLauncher`) API/permissions; fallback = gallery only.
3. `iosMain/ImageCompressor.ios.kt` is blind-written Kotlin/Native.
4. Test task name `:shared:testAndroidHostTest` (AGP 9 KMP library).
5. Default Gemini model `gemini-3.5-flash` (Google retires models; user can change it in Settings).
