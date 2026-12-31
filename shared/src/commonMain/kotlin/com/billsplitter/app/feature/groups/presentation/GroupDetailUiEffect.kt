/**
 * GroupDetailUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

sealed interface GroupDetailUiEffect {
    sealed interface Navigation : GroupDetailUiEffect {
        data class ToProfile(val username: String) : Navigation
        data object NavigateBack : Navigation
        data object ToSummary : Navigation
        data object ToAddExpense : Navigation
        /** All-groups "Settle up" with this group first: say "I paid" / answer a claim. */
        data class ToSettle(val groupId: String) : Navigation
        data object ToPro : Navigation
        data object ToReceiptStudio : Navigation
    }

    sealed interface Ui : GroupDetailUiEffect {
        data class ShowMessage(val message: String) : Ui
        data class ShareText(val text: String) : Ui
        data class CopyText(val text: String, val message: String, val openInstapay: Boolean = false) : Ui
    }
}
