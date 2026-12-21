/**
 * NotificationsIntent — [BackClicked] (top back circle), [Refresh] (screen shown again),
 * [ItemClicked] (open the notification's group).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.presentation

sealed interface NotificationsIntent {
    data object BackClicked : NotificationsIntent
    data object Refresh : NotificationsIntent
    data class OfferClicked(val offer: com.billsplitter.app.feature.offers.domain.model.Offer) : NotificationsIntent
    data object OfferDismissed : NotificationsIntent
    data class ItemClicked(val groupId: String?, val route: String = "") : NotificationsIntent
}
