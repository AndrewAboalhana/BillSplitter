package com.billsplitter.app.feature.summary.presentation

sealed interface SummaryUiEffect {
    sealed interface Navigation : SummaryUiEffect {
        data object NavigateBack : Navigation
        data object ToNewBill : Navigation
        data object ToReceiptStudio : Navigation
    }
}
