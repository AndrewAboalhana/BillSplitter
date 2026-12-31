/**
 * HomeIntent — every user action on the Home screen.
 *
 * - [NewBillClicked] / [ManualEntryClicked]: start a fresh bill (scan or type items).
 * - [GroupClicked]: open one group from the "Your groups" tiles.
 * - [SettleUpClicked]: the hero's "Settle up" pill; opens the first group where money is still owed.
 * - [GroupsClicked] / [SettingsClicked]: kept for navigation from other entry points.
 * - [NotificationsClicked]: the bell in the header → Notifications screen.
 * - [RecapClicked]: a «قسمتك» card (year or month).
 * - [Refresh]: reload groups/balances (screen re-shown, pull to refresh later).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.home.presentation

sealed interface HomeIntent {
    data object NewBillClicked : HomeIntent
    data object ManualEntryClicked : HomeIntent
    data object SettingsClicked : HomeIntent
    data object GroupsClicked : HomeIntent
    data class GroupClicked(val id: String) : HomeIntent
    data object SettleUpClicked : HomeIntent
    data object Refresh : HomeIntent
    data class OfferClicked(val offer: com.billsplitter.app.feature.offers.domain.model.Offer) : HomeIntent
    data object OfferDismissed : HomeIntent
    data object NotificationsClicked : HomeIntent
    /** «بيتنا» cards: which home, which tab, and what to do there. */
    data class HomeGroupClicked(val groupId: String, val tab: com.billsplitter.app.feature.household.presentation.HomeTab, val start: com.billsplitter.app.feature.household.domain.HomeStart?) : HomeIntent
    data object HomeSetupClicked : HomeIntent
    data object HomeSetupClosed : HomeIntent
    data object HomeSetupHidden : HomeIntent
    /** null = make a new group for the home. */
    data class HomeGroupPicked(val groupId: String?) : HomeIntent
    data class RecapClicked(val card: com.billsplitter.app.feature.recap.domain.model.RecapCard) : HomeIntent
}
