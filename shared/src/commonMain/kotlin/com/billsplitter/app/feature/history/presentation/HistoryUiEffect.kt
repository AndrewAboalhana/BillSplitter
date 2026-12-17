/**
 * HistoryUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.presentation

sealed interface HistoryUiEffect {
    data class ShowMessage(val message: String) : HistoryUiEffect
    data object ToReceiptStudio : HistoryUiEffect
    /** "Bill deleted" + "Undo" action. */
    data class ShowUndo(val message: String, val action: String) : HistoryUiEffect
}
