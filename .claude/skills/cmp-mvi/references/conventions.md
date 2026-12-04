# Conventions

## Packages & files
- Root package: `com.billsplitter.app` (independent of the store applicationId; never rename it for a rebrand).
- `feature/<name>/{domain,data,presentation}`; feature names are singular lowercase (`scan`, `people`).
- File = class name. `internal` for helpers not used outside the module.
- Android-only source stays in `androidMain` (+ `:androidApp` which is just Application/Activity/manifest/resources). iOS-only in `iosMain` + `iosApp/` (Swift shell).

## Naming
| Thing | Pattern |
|---|---|
| Intent | `sealed interface XIntent`; user verbs in past tense: `AddClicked`, `NameChanged`, `ItemRemoved` |
| Effect | `XUiEffect.Navigation.*` (`NavigateBack`, `ToSummary`) and `XUiEffect.Ui.*` (`ShowMessage`, `Launch…`) |
| State | `data class XUiState(override val isLoading, override val errorMessage, …) : BaseUiState` |
| Use case | `[Verb][Feature]UseCase` — `ScanReceiptUseCase`, `ToggleAssignmentUseCase` |
| Route | add to `enum class Route`, branch in `AppRoot`, navigate via lambdas |
| Koin | one module per feature (`scanModule`), appended to `appModules` |

## Layer boundaries
- domain → no imports from data/presentation/platform. Allowed: kotlin stdlib, coroutines `Flow`.
- data → domain + ktor/serialization + `core/platform`.
- presentation → domain only (never data classes, never Ktor).

## Dependencies & versions
All versions in `gradle/libs.versions.toml`. Add a lib = add to the catalog first. Material3 for CMP is `org.jetbrains.compose.material3` (version differs from the compose plugin). Bump rules: `docs/ARCHITECTURE.md#versions`.

## Design tokens
`design/tokens.json` is the source of truth for color/type/spacing; `AppColors.kt` mirrors it 1:1. A rebrand = change tokens → AppColors/AppTheme → regenerate Figma variables.

## Git
Conventional commits (`feat(scan): …`). Tag `vX.Y.Z` triggers both release workflows.
