/**
 * NotificationsUiEffect — one-off events: [Navigation.Back] pops the screen.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.presentation

sealed interface NotificationsUiEffect {
    sealed interface Navigation : NotificationsUiEffect {
        data object Back : Navigation
    }
}
