/**
 * HistoryIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.presentation

sealed interface HistoryIntent {
    data class ToggleExpanded(val id: Long) : HistoryIntent
    data object ClearClicked : HistoryIntent
    data object ClearConfirmed : HistoryIntent
    data object DialogDismissed : HistoryIntent
}
