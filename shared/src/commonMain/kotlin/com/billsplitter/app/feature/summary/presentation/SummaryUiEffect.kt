/**
 * SummaryUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.summary.presentation

sealed interface SummaryUiEffect {
    sealed interface Navigation : SummaryUiEffect {
        data object NavigateBack : Navigation
        data object ToNewBill : Navigation
        data object ToReceiptStudio : Navigation
    }
    sealed interface Ui : SummaryUiEffect {
        data class ShareText(val text: String) : Ui
    }
}
