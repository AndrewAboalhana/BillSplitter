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
    /** Filter chip: false = "الكل", true = "الشهر ده". */
    data class FilterChanged(val thisMonth: Boolean) : HistoryIntent
}
