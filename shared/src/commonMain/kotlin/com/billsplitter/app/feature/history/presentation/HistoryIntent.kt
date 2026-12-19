/**
 * HistoryIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.presentation

sealed interface HistoryIntent {
    data class ToggleExpanded(val id: Long) : HistoryIntent
    data class ShareClicked(val id: Long) : HistoryIntent
    /** Swiped a bill away; [UndoDelete] brings it back (snackbar action). */
    data class DeleteSwiped(val id: Long) : HistoryIntent
    data object UndoDelete : HistoryIntent
    data object ClearClicked : HistoryIntent
    data object ClearConfirmed : HistoryIntent
    data object DialogDismissed : HistoryIntent
    /** Filter chip tapped. */
    data class FilterChanged(val filter: HistoryFilter) : HistoryIntent
}
