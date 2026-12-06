package com.billsplitter.app.feature.receipt.presentation

sealed interface ReceiptStudioIntent {
    data class ThemeSelected(val id: String) : ReceiptStudioIntent
    data class CaptionChanged(val text: String) : ReceiptStudioIntent
    data object ShareClicked : ReceiptStudioIntent
    data object UpgradeClicked : ReceiptStudioIntent
    data object BackClicked : ReceiptStudioIntent
}
