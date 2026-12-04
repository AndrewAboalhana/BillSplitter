# Patterns

## 1. Reactive shared state (most common here)
```kotlin
init { viewModelScope.launch { observeBill().collect { bill -> setState { copy(items = bill.items) } } } }
```
Never snapshot once. Root-scoped VMs would go stale after "new bill".

## 2. Text field backed by a number
Keep the raw `String` in UiState (or `remember` in the row) and parse with `toDoubleOrZero()` (handles Arabic digits). Pushing a `Double` back into the field breaks typing "2.".

## 3. Platform picker + consent gate (scan flow)
Intent → VM checks key/consent → emits `Ui.LaunchCamera|LaunchGallery` → Screen owns the FileKit launcher and sends `ImagePicked(bytes)` back as an Intent. Launchers are Compose-bound, so they live in the Screen, not the VM. Consent state is in the VM (`showConsentDialog`, `pendingAfterConsent`).

## 4. One-shot messages
`sendEffect(Ui.ShowMessage("…"))` → Screen shows `SnackbarHostState.showSnackbar` in a coroutine scope. For a message that must appear on the *next* screen (e.g. after Save → back), emit it from the screen that stays alive or hold it in a repository flag.

## 5. Loading + error card
`isLoading=true, errorMessage=null` → work → `isLoading=false` + either data or `errorMessage`. Error UI = `ErrorCard` with a retry and a fallback action.

## 6. expect/actual recipe
```kotlin
// commonMain/core/platform/Haptics.kt
expect class Haptics { fun tick() }
// androidMain: actual class Haptics(private val context: Context) { … }  → provide in platformModule.android.kt
// iosMain:     actual class Haptics { … UIImpactFeedbackGenerator … }    → provide in platformModule.ios.kt
```
Prefer `expect fun` for stateless helpers (`compressToJpeg`), `expect class` when it needs injection.

## 7. Network call
`ReceiptScanDataSource`-style: interface in data/source; Ktor `HttpClient` injected from `coreModule`; errors → domain exception with a user-facing Arabic message; parse tolerantly (`isLenient`, manual JsonElement access) because LLM output is messy.

## 8. Search / list filtering (future features)
State holds `query` + `allItems`; derive `visibleItems` as a computed property on the UiState, not a second stored list.

## 9. Pagination (future)
State: `items`, `page`, `endReached`, `isLoading`. Intent `LoadNextPage` guarded by `!isLoading && !endReached`; use case returns `Result<Page<T>>`.

## 10. Form validation (future)
Validation in a `Validate[X]UseCase` returning a sealed result; state holds `fieldErrors: Map<Field, String>`; Next/Save intent is a no-op + effect when invalid.

## 11. Testing
- Use cases/parsers: pure `kotlin.test` in `commonTest` (see `CalculateSharesUseCaseTest`).
- ViewModels: `kotlinx-coroutines-test` with `Dispatchers.setMain`, fake repositories (hand-written, no mocking lib).
