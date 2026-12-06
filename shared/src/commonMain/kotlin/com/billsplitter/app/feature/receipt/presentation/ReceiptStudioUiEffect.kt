package com.billsplitter.app.feature.receipt.presentation

sealed interface ReceiptStudioUiEffect {
    sealed interface Navigation : ReceiptStudioUiEffect {
        data object NavigateBack : Navigation
        data object ToPro : Navigation
        data object ToMemories : Navigation
    }

    sealed interface Ui : ReceiptStudioUiEffect {
        data class ShareText(val text: String) : Ui
        data class ShowMessage(val message: String) : Ui
    }
}
