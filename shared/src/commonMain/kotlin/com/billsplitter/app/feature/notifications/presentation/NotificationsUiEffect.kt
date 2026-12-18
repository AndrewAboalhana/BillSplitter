/**
 * NotificationsUiEffect — [Navigation.Back] pops the screen; [Navigation.ToGroup] opens GroupDetail
 * (the group is already set as active).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.presentation

sealed interface NotificationsUiEffect {
    sealed interface Navigation : NotificationsUiEffect {
        data object Back : Navigation
        data object ToGroup : Navigation
        /** Announcement tap: open the screen with this key. */
        data class ToRoute(val key: String) : Navigation
    }
}
