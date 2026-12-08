/**
 * NotificationsViewModel — loads upcoming offers once; a failed load just shows the empty state.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.offers.domain.usecase.GetUpcomingOffersUseCase
import kotlinx.coroutines.launch

class NotificationsViewModel(
    private val getOffers: GetUpcomingOffersUseCase,
) : BaseViewModel<NotificationsIntent, NotificationsUiState, NotificationsUiEffect>(NotificationsUiState()) {

    init {
        viewModelScope.launch {
            val list = getOffers().getOrDefault(emptyList())
            setState { copy(isLoading = false, offers = list) }
        }
    }

    override fun onIntent(intent: NotificationsIntent) {
        when (intent) {
            NotificationsIntent.BackClicked -> sendEffect(NotificationsUiEffect.Navigation.Back)
        }
    }
}
