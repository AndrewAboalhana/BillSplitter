/**
 * HomeUiEffect — one-shot navigation events emitted by [HomeViewModel] and handled in AppRoot.
 *
 * [ToGroup] is sent after the group was made the active one (OpenGroupUseCase), so GroupDetail opens on it.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.home.presentation

sealed interface HomeUiEffect {
    sealed interface Navigation : HomeUiEffect {
        data object ToScan : Navigation
        data object ToSettings : Navigation
        data object ToGroups : Navigation
        data object ToGroup : Navigation
        /** "Settle up": every open balance, group by group. */
        data object ToSettle : Navigation
        data object ToNotifications : Navigation
        data object ToRecap : Navigation
        data class ToHomeTab(val tab: com.billsplitter.app.feature.household.presentation.HomeTab) : Navigation
    }
}
