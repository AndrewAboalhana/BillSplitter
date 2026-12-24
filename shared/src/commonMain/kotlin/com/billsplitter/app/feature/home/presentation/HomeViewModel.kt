/**
 * HomeViewModel — feeds the Home screen.
 *
 * Observes local bill history (recent bills) and the auth user (greeting name). Whenever a user is signed in it loads
 * the groups overview (my balance per group) so the hero can show total owed / owe: the last known one at once, then the
 * fresh one. Guests just see the scan hero.
 * It also loads upcoming partner offers (public) for the "قريباً مع Split" carousel and the bell dot.
 * Group tiles call [OpenGroupUseCase] before navigating, so GroupDetail reads the right group from the repository.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.home.presentation

import com.billsplitter.app.core.i18n.tr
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
    private val remoteConfig: com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase,
    private val trackOfferClick: com.billsplitter.app.feature.offers.domain.usecase.TrackOfferClickUseCase,
    private val getRecapCards: com.billsplitter.app.feature.recap.domain.usecase.GetRecapCardsUseCase,
    private val recapSession: com.billsplitter.app.feature.recap.domain.RecapSession,
) : BaseViewModel<HomeIntent, HomeUiState, HomeUiEffect>(HomeUiState()) {

    private var userId: String? = null
    private var groupsJob: kotlinx.coroutines.Job? = null
    /** Asked to refresh while a load was running: run once more after it, so a new expense is never missed. */
    private var reloadGroups = false

    init {
        loadOffers()
        viewModelScope.launch { observeHistory().collect { list -> setState { copy(recent = list.take(3)) } } }
        viewModelScope.launch {
            observeUser().collect { user ->
                groupsJob?.cancel(); reloadGroups = false
                userId = user?.id
                if (user == null) getGroupsOverview.forget()
                // Last known balances first, so a returning user never sees the "no groups" Home while loading.
                val last = user?.let { getGroupsOverview.cached(it.id) }
                setState { copy(userName = user?.displayName?.takeIf { it.isNotBlank() }, groups = last.orEmpty(), recapCards = emptyList(), groupsDone = user == null || last != null) }
                if (user != null) loadGroups()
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
            is HomeIntent.OfferClicked -> { setState { copy(openOffer = intent.offer) }; viewModelScope.launch { trackOfferClick(intent.offer.id) } }
            HomeIntent.OfferDismissed -> setState { copy(openOffer = null) }
            HomeIntent.Refresh -> { loadGroups(); loadOffers() }
            is HomeIntent.RecapClicked -> { recapSession.period.value = intent.card.period; sendEffect(HomeUiEffect.Navigation.ToRecap) }
            HomeIntent.NotificationsClicked -> sendEffect(HomeUiEffect.Navigation.ToNotifications)
        }
    }

    /** Offers are public (RLS); failures just keep the section hidden. */
    private fun loadOffers() {
        viewModelScope.launch {
            // Server banner + the offers switch follow app_config (fetched by the update check at start).
            remoteConfig().collect { c ->
                val now = com.billsplitter.app.core.ui.nowMs()
                val text = c?.let { tr(it.bannerAr, it.bannerEn.ifBlank { it.bannerAr }) }.orEmpty()
                val live = text.isNotBlank() && (c?.bannerUntilMs ?: 0L).let { it == 0L || it > now }
                setState { copy(banner = if (live) text else "", bannerWarning = c?.bannerWarning == true, offersEnabled = c?.isOn(com.billsplitter.app.feature.update.domain.model.Flags.OFFERS) ?: true) }
            }
        }
        viewModelScope.launch {
            getOffers().onSuccess { list -> setState { copy(offers = list) } }
            setState { copy(offersDone = true) }
        }
    }

    /** The server decides the season; a kind switched off here (year / month separately) never shows. Old server → no card. */
    private suspend fun loadRecap() {
        val on = remoteConfig.isOn(com.billsplitter.app.feature.update.domain.model.Flags.RECAP_YEAR) || remoteConfig.isOn(com.billsplitter.app.feature.update.domain.model.Flags.RECAP_MONTH)
        val cards = if (on) getRecapCards().getOrNull()?.filter { remoteConfig.isOn(it.period.flag) } else emptyList()
        if (cards != null) setState { copy(recapCards = cards) }
    }

    private fun loadGroups() {
        val id = userId ?: return
        if (groupsJob?.isActive == true) { reloadGroups = true; return }
        groupsJob = viewModelScope.launch {
            do {
                reloadGroups = false
                getGroupsOverview(id).onSuccess { list -> setState { copy(groups = list) } }
                setState { copy(groupsDone = true) } // the bell dot and recap card may arrive later
                loadRecap()
                getNotifications().onSuccess { list -> setState { copy(unreadCount = list.count { !it.read }) } }
            } while (reloadGroups)
        }
    }
}
