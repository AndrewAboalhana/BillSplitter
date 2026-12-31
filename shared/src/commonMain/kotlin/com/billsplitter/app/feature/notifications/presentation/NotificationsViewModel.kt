/**
 * NotificationsViewModel — loads the feed + offers; once shown, marks everything read (the Home bell dot clears).
 * Tapping a row sets the group active and navigates to it.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.deeplink.PendingGroupOpen
import com.billsplitter.app.feature.groups.domain.usecase.OpenGroupUseCase
import com.billsplitter.app.feature.notifications.domain.usecase.GetNotificationsUseCase
import com.billsplitter.app.feature.notifications.domain.usecase.MarkNotificationsReadUseCase
import com.billsplitter.app.feature.offers.domain.usecase.GetUpcomingOffersUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class NotificationsViewModel(
    private val getNotifications: GetNotificationsUseCase,
    private val markRead: MarkNotificationsReadUseCase,
    private val getOffers: GetUpcomingOffersUseCase,
    private val openGroup: OpenGroupUseCase,
    private val trackOfferClick: com.billsplitter.app.feature.offers.domain.usecase.TrackOfferClickUseCase,
    private val pendingGroup: PendingGroupOpen,
) : BaseViewModel<NotificationsIntent, NotificationsUiState, NotificationsUiEffect>(NotificationsUiState()) {

    override fun onIntent(intent: NotificationsIntent) {
        when (intent) {
            NotificationsIntent.BackClicked -> sendEffect(NotificationsUiEffect.Navigation.Back)
            NotificationsIntent.Refresh -> load()
            is NotificationsIntent.OfferClicked -> { setState { copy(openOffer = intent.offer) }; viewModelScope.launch { trackOfferClick(intent.offer.id) } }
            NotificationsIntent.OfferDismissed -> setState { copy(openOffer = null) }
            is NotificationsIntent.ItemClicked -> when {
                intent.route == PendingGroupOpen.SETTLE -> { pendingGroup.focusSettle(intent.groupId); sendEffect(NotificationsUiEffect.Navigation.ToRoute(intent.route)) }
                intent.groupId != null && (intent.route == PendingGroupOpen.HOME_SHOP || intent.route == PendingGroupOpen.HOME_BILLS) -> pendingGroup.offerTap(intent.groupId, intent.route)
                intent.groupId != null -> { openGroup(intent.groupId); sendEffect(NotificationsUiEffect.Navigation.ToGroup) }
                intent.route.isNotBlank() -> sendEffect(NotificationsUiEffect.Navigation.ToRoute(intent.route))
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            val feed = async { getNotifications().getOrDefault(emptyList()) }
            val offers = async { getOffers().getOrDefault(emptyList()) }
            val items = feed.await()
            val offerList = offers.await()
            setState { copy(isLoading = false, items = items, offers = offerList) }
            // Seen = read. The unread dots stay visible for this visit (state keeps read = false).
            if (items.any { !it.read }) markRead(null)
        }
    }
}
