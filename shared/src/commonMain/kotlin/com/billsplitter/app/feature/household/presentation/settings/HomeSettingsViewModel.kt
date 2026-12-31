/**
 * HomeSettingsViewModel — a switch moves at once and goes back if the server refuses.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.settings

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.household.domain.model.HomePrefs
import com.billsplitter.app.feature.household.domain.HomeWidgets
import com.billsplitter.app.feature.household.domain.repository.HomeWidgetStore
import com.billsplitter.app.feature.household.domain.repository.ShoppingRepository
import com.billsplitter.app.feature.household.presentation.HomeToast
import com.billsplitter.app.feature.update.domain.model.Flags
import com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class HomeSettingsViewModel(private val repository: ShoppingRepository, private val remoteConfig: ObserveRemoteConfigUseCase, private val widget: HomeWidgetStore, private val widgets: HomeWidgets?) :
    BaseViewModel<HomeSettingsIntent, HomeSettingsUiState, HomeSettingsUiEffect>(HomeSettingsUiState()) {

    private val queue = Mutex()
    /** Last switches the server confirmed. */
    private var saved: HomePrefs? = null
    private var toastJob: Job? = null

    init { viewModelScope.launch { repository.homes.collect { h -> setState { copy(homes = h.orEmpty()) } } } }

    override fun onIntent(intent: HomeSettingsIntent) {
        when (intent) {
            HomeSettingsIntent.Shown -> load()
            HomeSettingsIntent.BackClicked -> sendEffect(HomeSettingsUiEffect.Navigation.NavigateBack)
            is HomeSettingsIntent.PrefsChanged -> {
                setState { copy(prefs = intent.prefs) }
                viewModelScope.launch {
                    queue.withLock {
                        repository.setPrefs(intent.prefs).onSuccess { saved = intent.prefs }
                            .onFailure { e -> if (uiState.value.prefs == intent.prefs) setState { copy(prefs = saved) }; toast(e.toUserMessage()) }
                    }
                }
            }
            HomeSettingsIntent.HideAmountsToggled -> { widget.hideAmounts = !widget.hideAmounts; setState { copy(hideAmounts = widget.hideAmounts) }; widgets?.sync() }
            is HomeSettingsIntent.StopClicked -> setState { copy(confirmStop = intent.home) }
            HomeSettingsIntent.StopConfirmed -> {
                val home = uiState.value.confirmStop ?: return
                setState { copy(confirmStop = null) }
                viewModelScope.launch {
                    repository.setHome(home.groupId, false).onSuccess { toast(tr("${home.name} بقى جروب عادي", "${home.name} is a normal group now"), tr("الليستة والفواتير محفوظين لو رجّعته", "The list and bills are kept if you turn it back on")) }.onFailure { toast(it.toUserMessage()) }
                    repository.overview()
                }
            }
            HomeSettingsIntent.Dismissed -> setState { copy(confirmStop = null, toast = null) }
        }
    }

    private fun load() {
        setState { copy(isLoading = prefs == null, errorMessage = null, shoppingOn = remoteConfig.isOn(Flags.HOME_SHOPPING), billsOn = remoteConfig.isOn(Flags.HOME_BILLS), urgentOn = remoteConfig.isOn(Flags.HOME_URGENT), suggestOn = remoteConfig.isOn(Flags.HOME_SUGGEST), widgetOn = widgets != null && remoteConfig.isOn(Flags.HOME_WIDGET), hideAmounts = widget.hideAmounts) }
        viewModelScope.launch {
            queue.withLock { repository.prefs().onSuccess { p -> saved = p; setState { copy(prefs = p, isLoading = false) } }.onFailure { e -> setState { copy(isLoading = false, errorMessage = if (prefs == null) e.toUserMessage() else null) } } }
            repository.overview()
        }
    }

    private fun toast(text: String, caption: String? = null) {
        toastJob?.cancel(); setState { copy(toast = HomeToast(0, text, caption)) }
        toastJob = viewModelScope.launch { delay(4_500); setState { copy(toast = null) } }
    }
}
