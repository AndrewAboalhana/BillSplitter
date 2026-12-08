/**
 * HomeViewModel — feeds the Home screen.
 *
 * Observes local bill history (recent bills) and the auth user (greeting name). Whenever a user is signed in it loads
 * the groups overview (my balance per group) so the hero can show total owed / owe. Guests just see the scan hero.
 * It also loads upcoming partner offers (public) for the "قريباً مع Split" carousel and the bell dot.
 * Group tiles call [OpenGroupUseCase] before navigating, so GroupDetail reads the right group from the repository.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.home.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.bill.domain.usecase.EnableManualEntryUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ResetBillUseCase
import com.billsplitter.app.feature.groups.domain.usecase.GetGroupsOverviewUseCase
import com.billsplitter.app.feature.groups.domain.usecase.OpenGroupUseCase
import com.billsplitter.app.feature.history.domain.usecase.ObserveHistoryUseCase
import kotlinx.coroutines.launch

import com.billsplitter.app.feature.offers.domain.usecase.GetUpcomingOffersUseCase

class HomeViewModel(
    private val resetBill: ResetBillUseCase,
    private val enableManualEntry: EnableManualEntryUseCase,
    private val observeHistory: ObserveHistoryUseCase,
    private val observeUser: ObserveAuthUserUseCase,
    private val getGroupsOverview: GetGroupsOverviewUseCase,
    private val openGroup: OpenGroupUseCase,
    private val getOffers: GetUpcomingOffersUseCase,
    private val getNotifications: com.billsplitter.app.feature.notifications.domain.usecase.GetNotificationsUseCase,
) : BaseViewModel<HomeIntent, HomeUiState, HomeUiEffect>(HomeUiState()) {

    init {
        loadOffers()
        viewModelScope.launch { observeHistory().collect { list -> setState { copy(recent = list.take(3)) } } }
        viewModelScope.launch {
            observeUser().collect { user ->
                setState { copy(userName = user?.displayName?.takeIf { it.isNotBlank() }, groups = if (user == null) emptyList() else groups) }
                if (user != null) loadGroups() else setState { copy(groupsDone = true) }
            }
        }
    }

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.NewBillClicked -> { resetBill(); sendEffect(HomeUiEffect.Navigation.ToScan) }
            HomeIntent.ManualEntryClicked -> { resetBill(); enableManualEntry(); sendEffect(HomeUiEffect.Navigation.ToScan) }
            HomeIntent.SettingsClicked -> sendEffect(HomeUiEffect.Navigation.ToSettings)
            HomeIntent.GroupsClicked -> sendEffect(HomeUiEffect.Navigation.ToGroups)
            is HomeIntent.GroupClicked -> { openGroup(intent.id); sendEffect(HomeUiEffect.Navigation.ToGroup) }
            HomeIntent.SettleUpClicked -> {
                val target = uiState.value.groups.firstOrNull { (it.myBalanceCents ?: 0L) != 0L } ?: uiState.value.groups.firstOrNull()
                if (target != null) { openGroup(target.group.id); sendEffect(HomeUiEffect.Navigation.ToGroup) } else sendEffect(HomeUiEffect.Navigation.ToGroups)
            }
            HomeIntent.Refresh -> { if (uiState.value.userName != null) loadGroups(); loadOffers() }
            HomeIntent.NotificationsClicked -> sendEffect(HomeUiEffect.Navigation.ToNotifications)
        }
    }

    /** Offers are public (RLS); failures just keep the section hidden. */
    private fun loadOffers() {
        viewModelScope.launch {
            getOffers().onSuccess { list -> setState { copy(offers = list) } }
            setState { copy(offersDone = true) }
        }
    }

    private fun loadGroups() {
        viewModelScope.launch {
            getGroupsOverview().onSuccess { list -> setState { copy(groups = list) } }
            getNotifications().onSuccess { list -> setState { copy(unreadCount = list.count { !it.read }) } }
            setState { copy(groupsDone = true) }
        }
    }
}
