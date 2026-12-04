# Architecture

```
AppRoot ─ AppNavigator(stack of Route) ─ Screens(koinViewModel)
Screen ⇄ ViewModel(BaseViewModel: StateFlow<UiState> + Channel<Effect>)
ViewModel → UseCases → Repository(interface, domain)
Repository impl → DataSource (Ktor | KeyValueStore | in-memory)
```
- **BillRepository**: in-memory single source of truth for the current bill, shared by Scan/People/Assign/Summary. ViewModels are root-scoped (live as long as the Activity/app) so they *observe* it.
- **SettingsRepository** persists via `KeyValueStore` (SharedPreferences / NSUserDefaults). Keys are plaintext in v1 (Keystore/Keychain in backlog).
- **Scan**: image bytes → `compressToJpeg` (expect/actual, 1024px, q82, EXIF-aware on Android) → base64 → provider DataSource → text → `parseScanJson` (strip fences, first `{…}`, tolerant numbers).
- **Platform split**: `core/platform` expects: `KeyValueStore`, `PlatformBackHandler`, `compressToJpeg`; `di.platformModule`.
- **iOS embedding**: Gradle builds static `Shared.framework`; Swift calls `IosEntryKt.startKoinForIos()` then `MainViewController()`.
- **AGP 9 layout**: `shared` uses `com.android.kotlin.multiplatform.library`; `androidApp` is a plain `com.android.application` (no kotlin-android plugin).

## Versions
Kotlin 2.4.21 (+compose compiler same) · CMP 1.12.2 · Material3-CMP 1.12.0-alpha03 · AGP 9.2.1 · Gradle 9.4.1 · Koin 4.2.2 · Ktor 3.6.1 · coroutines/serialization 1.11.0 · JetBrains lifecycle 2.11.0 · FileKit 0.17.0. compileSdk/targetSdk = 37 (required by Compose 1.12.x + FileKit 0.17 + lifecycle 2.11). Build verified Dec 2026.

## Extension points (for the post-launch plans)
- New UI/brand → tokens + `AppTheme` + `Components.kt` only.
- New features → `feature/<name>` + Route (see cmp-mvi skill).
- Backend later → new `DataSource` impls behind the same repository interfaces.
- Navigation 3 → replace `AppNavigator`/`AppRoot` only.
