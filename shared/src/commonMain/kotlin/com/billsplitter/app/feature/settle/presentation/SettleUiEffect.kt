/**
 * SettleUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settle.presentation

sealed interface SettleUiEffect {
    sealed interface Navigation : SettleUiEffect {
        data object NavigateBack : Navigation
    }

    sealed interface Ui : SettleUiEffect {
        data class ShowMessage(val message: String) : Ui
        data class CopyText(val text: String, val message: String) : Ui
        /** Someone without an account: open WhatsApp with this text ready, they pick the chat. */
        data class OpenWhatsApp(val text: String) : Ui
    }
}
