---
name: cmp-mvi
description: Compose Multiplatform (Android + iOS) MVI architecture for this repo. Use for ANY work that adds or changes a feature, screen, ViewModel, UiState, Intent, UiEffect, UseCase, Repository, DataSource, Koin module, or an expect/actual platform API. Generate all layers unless told otherwise.
---

# CMP MVI skill (Bill Splitter)

Same strict MVI as the Android-only `android-mvi` skill, adapted for Compose Multiplatform: **everything lives in `shared/src/commonMain`** unless it touches a platform API (then `expect/actual`).

## Where things go
```
shared/src/commonMain/kotlin/com/billsplitter/app/
├── core/{base,ui,platform,network,navigation}   ← shared infra (see CLAUDE.md)
├── di/AppModules.kt                              ← Koin modules (register every new class here)
├── AppRoot.kt                                    ← routes → screens
└── feature/<feature>/
    ├── domain/{model,repository,usecase}         ← pure Kotlin, NO compose/ktor/android/ios imports
    ├── data/{source,repository}                  ← Ktor / KeyValueStore / in-memory
    └── presentation/                             ← <Feature>{ViewModel,UiState,Intent,UiEffect,Screen}.kt
shared/src/androidMain|iosMain/...                ← only actual implementations + entry points
shared/src/commonTest/...                         ← use case + parser tests (kotlin.test)
```
A feature that only reads/writes the shared bill needs no data layer (use `BillRepository` use cases).

## The 11-file checklist (full feature)
Model · Repository (interface) · `[Verb][Feature]UseCase` (one file each) · DataSource (interface) · DataSourceImpl · RepositoryImpl · UiState · Intent · UiEffect · ViewModel · Screen. Plus: Koin registration, route in `Route.kt` + `AppRoot.kt`, a test for any non-trivial use case. Use `references/templates.md`.

## Rules (non-negotiable)
1. **Base classes**: `BaseViewModel<Intent, State, Effect>` + `BaseUiState` (`isLoading`, `errorMessage`). State changes only via `setState { copy(...) }`.
2. **Effects**: `Channel` + `receiveAsFlow` (already in BaseViewModel). Split `Navigation` and `Ui` sub-interfaces. Collect with `CollectEffects(viewModel.effect) { ... }` — never a raw LaunchedEffect.
3. **Screen / Content split**: `XScreen` wires VM + effects + platform launchers; `private XContent(uiState, onIntent)` is pure UI and previewable. Screens take navigation as lambdas (`onNavigateToX`), never a navigator.
4. **No business logic in ViewModels**: call use cases. Use cases are `operator fun invoke`, `[Verb][Feature]UseCase`.
5. **State lives in repositories when shared** across steps (bill, settings): ViewModels are *root-scoped* (they outlive their screen), so observe `StateFlow`s from the repository in `init` instead of copying data once. Any "reset" must flow through the repository.
6. **Common code is KMP-pure**: no `java.*`, `android.*`, `String.format`, `System.*`. Use `kotlin.io.encoding.Base64`, `kotlin.math`, `format2()` from `core/ui/Format.kt`. Time/IO/etc → add an `expect/actual` in `core/platform`.
7. **expect/actual**: declare in `commonMain/core/platform/<Name>.kt`, implement in `androidMain/.../<Name>.android.kt` and `iosMain/.../<Name>.ios.kt`. Providers needing a `Context` go through `platformModule` in `di/`.
8. **DI = Koin**: `viewModelOf(::XViewModel)`, `factory { UseCase(get()) }`, `single<Repo> { Impl(get()) }`. `koinViewModel()` in Screens.
9. **Compose**: `collectAsStateWithLifecycle()` (never `collectAsState`). Colors from `AppColors`, text styles from `MaterialTheme.typography`, frame from `StepScaffold`, controls from `core/ui/Components.kt`. **No hard-coded colors/fonts in features** (rebrand = edit `AppColors`/`AppTheme` only).
10. **UI strings**: user-facing text is Arabic (RTL forced in `AppTheme`). Keep strings in the Screen/ViewModel for v1; when localizing, move to `composeResources/values/strings.xml` and `stringResource(Res.string.x)`.
11. **Errors**: use cases return `Result<T>`; data layer wraps with `runCatching` but rethrows `CancellationException`. Messages that reach the user are already Arabic (`ScanException`).
12. **Naming**: exact `[Feature]ViewModel/UiState/Intent/UiEffect/Screen`, `[Verb][Feature]UseCase`, `[Feature]RepositoryImpl`, `[Feature]DataSource(Impl)`. One responsibility per file.

## Partial requests
| User says | Do |
|---|---|
| "add feature X" | all 11 files + Koin + route + test |
| "add use case Y" | `YUseCase.kt` + register in `AppModules.kt` + test |
| "new screen" | Intent/State/Effect/ViewModel/Screen + route + `AppRoot` branch |
| "call a platform API" | `expect` in core/platform + both `actual`s + DI if it needs Context |
| "new field in state" | UiState + reducer in VM + Content, nothing else |
| "restyle / rebrand" | only `design/tokens.json`, `AppColors`, `AppTheme`, `Components.kt` |

## After every change
1. `./gradlew :shared:testAndroidHostTest` (and `:androidApp:assembleDebug`).
2. If you touched `iosMain`/expect-actual/Kotlin-Native-sensitive code: `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64` (CI runs it on macOS).
3. Update `TASKS.md` and, if behavior changed, `docs/ARCHITECTURE.md`.

See `references/conventions.md`, `references/patterns.md`, `references/templates.md`.
