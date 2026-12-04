# Templates — replace `[Feature]` / `[feature]` / `[Verb]`

All files under `shared/src/commonMain/kotlin/com/billsplitter/app/feature/[feature]/`.

### domain/model/[Feature]Model.kt
```kotlin
package com.billsplitter.app.feature.[feature].domain.model
data class [Feature]Model(val id: String /* fields */)
```
### domain/repository/[Feature]Repository.kt
```kotlin
interface [Feature]Repository { suspend fun get[Feature](): Result<[Feature]Model> }
```
### domain/usecase/Get[Feature]UseCase.kt
```kotlin
class Get[Feature]UseCase(private val repository: [Feature]Repository) {
    suspend operator fun invoke(): Result<[Feature]Model> = repository.get[Feature]()
}
```
### data/source/[Feature]DataSource.kt + [Feature]DataSourceImpl.kt
```kotlin
interface [Feature]DataSource { suspend fun fetch[Feature](): [Feature]Dto }
class [Feature]DataSourceImpl(private val client: HttpClient) : [Feature]DataSource {
    override suspend fun fetch[Feature]() = client.get("…").body<[Feature]Dto>()
}
@Serializable data class [Feature]Dto(val id: String)
```
### data/repository/[Feature]RepositoryImpl.kt
```kotlin
class [Feature]RepositoryImpl(private val dataSource: [Feature]DataSource) : [Feature]Repository {
    override suspend fun get[Feature]() = try {
        Result.success(dataSource.fetch[Feature]().toDomain())
    } catch (e: CancellationException) { throw e } catch (e: Exception) { Result.failure(e) }
}
```
### presentation/[Feature]UiState.kt / Intent.kt / UiEffect.kt
```kotlin
data class [Feature]UiState(override val isLoading: Boolean = false, override val errorMessage: String? = null) : BaseUiState
sealed interface [Feature]Intent { data object LoadData : [Feature]Intent; data object BackClicked : [Feature]Intent }
sealed interface [Feature]UiEffect {
    sealed interface Navigation : [Feature]UiEffect { data object NavigateBack : Navigation }
    sealed interface Ui : [Feature]UiEffect { data class ShowMessage(val message: String) : Ui }
}
```
### presentation/[Feature]ViewModel.kt
```kotlin
class [Feature]ViewModel(private val get[Feature]: Get[Feature]UseCase) :
    BaseViewModel<[Feature]Intent, [Feature]UiState, [Feature]UiEffect>([Feature]UiState()) {
    init { onIntent([Feature]Intent.LoadData) }
    override fun onIntent(intent: [Feature]Intent) = when (intent) {
        [Feature]Intent.LoadData -> load()
        [Feature]Intent.BackClicked -> sendEffect([Feature]UiEffect.Navigation.NavigateBack)
    }
    private fun load() { viewModelScope.launch {
        setState { copy(isLoading = true, errorMessage = null) }
        get[Feature]().onSuccess { setState { copy(isLoading = false) } }
                      .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.message) } }
    } }
}
```
### presentation/[Feature]Screen.kt
```kotlin
@Composable
fun [Feature]Screen(onNavigateBack: () -> Unit, viewModel: [Feature]ViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    CollectEffects(viewModel.effect) { e -> when (e) {
        [Feature]UiEffect.Navigation.NavigateBack -> onNavigateBack()
        is [Feature]UiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(e.message) }
    } }
    [Feature]Content(uiState, snackbar, viewModel::onIntent)
}
@Composable private fun [Feature]Content(uiState: [Feature]UiState, snackbar: SnackbarHostState, onIntent: ([Feature]Intent) -> Unit) {
    StepScaffold(title = "…", snackbar = snackbar, onBack = { onIntent([Feature]Intent.BackClicked) }) { /* UI */ }
}
```
### Wiring (don't forget)
1. `di/AppModules.kt`: `val [feature]Module = module { single<[Feature]Repository> {…}; factory { Get[Feature]UseCase(get()) }; viewModelOf(::[Feature]ViewModel) }` + add to `appModules`.
2. `core/navigation/Route.kt` + branch in `AppRoot.kt` + a `navigator.navigate(Route.[Feature])` from the caller.
3. Test in `commonTest` for each non-trivial use case.
