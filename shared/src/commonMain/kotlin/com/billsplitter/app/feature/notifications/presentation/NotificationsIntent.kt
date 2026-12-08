/**
 * NotificationsIntent — user actions: [BackClicked] (top back circle).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.presentation

sealed interface NotificationsIntent {
    data object BackClicked : NotificationsIntent
}
