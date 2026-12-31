/**
 * HomeTabsViewModel — is the open group a home, and what is waiting in it.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.groups.domain.usecase.ObserveActiveGroupIdUseCase
import com.billsplitter.app.feature.household.domain.model.HomeOverview
import com.billsplitter.app.feature.household.domain.repository.ShoppingRepository
import com.billsplitter.app.feature.update.domain.model.Flags
import com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class HomeTabsUiState(
    override val isLoading: Boolean = false, override val errorMessage: String? = null, val home: HomeOverview? = null, /** The server answered: "not a home" is certain. */ val known: Boolean = false,
    val shoppingOn: Boolean = false, val billsOn: Boolean = false,
) : BaseUiState {
    val isHome: Boolean get() = home != null
    /** null = both features are off: nothing to show. */
    internal val info: HomeTabsInfo? get() = if (shoppingOn || billsOn) HomeTabsInfo(shoppingOn, billsOn, home?.count ?: 0, home?.billsSoon ?: 0) else null
}

sealed interface HomeTabsIntent { data object Refresh : HomeTabsIntent }

class HomeTabsViewModel(private val repository: ShoppingRepository, activeGroup: ObserveActiveGroupIdUseCase, private val remoteConfig: ObserveRemoteConfigUseCase) :
    BaseViewModel<HomeTabsIntent, HomeTabsUiState, Nothing>(HomeTabsUiState()) {

    init {
        viewModelScope.launch {
            combine(repository.homes, activeGroup()) { homes, id -> homes?.firstOrNull { it.groupId == id } to (homes != null) }.collect { (h, known) -> setState { copy(home = h, known = known) } }
        }
    }

    override fun onIntent(intent: HomeTabsIntent) {
        val shopping = remoteConfig.isOn(Flags.HOME_SHOPPING); val bills = remoteConfig.isOn(Flags.HOME_BILLS)
        setState { copy(shoppingOn = shopping, billsOn = bills) }
        if (shopping || bills) viewModelScope.launch { repository.overview() }
    }
}
