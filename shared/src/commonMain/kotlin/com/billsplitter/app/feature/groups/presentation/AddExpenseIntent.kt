/**
 * AddExpenseIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

sealed interface AddExpenseIntent {
    /** Screen entered: (re)load the members of the active group and reset the form. */
    data object Started : AddExpenseIntent
    data object RetryClicked : AddExpenseIntent
    data class TitleChanged(val value: String) : AddExpenseIntent
    data class AmountChanged(val value: String) : AddExpenseIntent
    data class PayerSelected(val memberId: String) : AddExpenseIntent
    data object MultiPayerToggled : AddExpenseIntent
    data class PayerAmountChanged(val memberId: String, val value: String) : AddExpenseIntent
    data class ParticipantToggled(val memberId: String) : AddExpenseIntent
    data object SelectAllClicked : AddExpenseIntent
    data object ScanClicked : AddExpenseIntent
    /** Scan (or type) the items and give each item to specific members. */
    data object ItemSplitClicked : AddExpenseIntent
    data object SaveClicked : AddExpenseIntent
    data object DuplicateConfirmed : AddExpenseIntent
    data object DuplicateDismissed : AddExpenseIntent
    data object BackClicked : AddExpenseIntent
}
