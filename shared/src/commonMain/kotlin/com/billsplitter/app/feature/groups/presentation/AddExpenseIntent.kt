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
    /** "بالتساوي": the item split is kept, only not used. */
    data object EqualSplitClicked : AddExpenseIntent
    /** "بالأصناف": back to the kept split, or scan (or type) the items first. */
    data object ItemSplitClicked : AddExpenseIntent
    /** "عدّل التوزيع": reopen the same items with the same people on them. */
    data object EditItemSplitClicked : AddExpenseIntent
    /** Camera while a split exists: "تبدأ فاتورة جديدة؟". */
    data object RescanConfirmed : AddExpenseIntent
    data object RescanDismissed : AddExpenseIntent
    data object SaveClicked : AddExpenseIntent
    data object DuplicateConfirmed : AddExpenseIntent
    data object DuplicateDismissed : AddExpenseIntent
    data object BackClicked : AddExpenseIntent
}
