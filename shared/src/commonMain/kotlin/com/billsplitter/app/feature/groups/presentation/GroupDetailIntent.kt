/**
 * GroupDetailIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.feature.groups.domain.model.Transfer

sealed interface GroupDetailIntent {
    data class MemberProfileClicked(val username: String) : GroupDetailIntent
    data object Refresh : GroupDetailIntent
    data object RetryClicked : GroupDetailIntent
    data object SummaryClicked : GroupDetailIntent
    data object AddExpenseClicked : GroupDetailIntent
    data object UpgradeClicked : GroupDetailIntent
    data object ShareReceiptClicked : GroupDetailIntent
    data object InviteClicked : GroupDetailIntent
    data class InviteForMemberClicked(val memberId: String) : GroupDetailIntent
    data object ShareInviteClicked : GroupDetailIntent
    data object CloseInviteClicked : GroupDetailIntent
    data object RevokeInvitesClicked : GroupDetailIntent
    data object AddGhostClicked : GroupDetailIntent
    data class GhostNameChanged(val value: String) : GroupDetailIntent
    data object GhostConfirmed : GroupDetailIntent
    data object GhostCancelled : GroupDetailIntent
    data class SettleClicked(val transfer: Transfer) : GroupDetailIntent
    data object SettleConfirmed : GroupDetailIntent
    data class RemoveMemberClicked(val memberId: String) : GroupDetailIntent
    data object RemoveMemberConfirmed : GroupDetailIntent
    data class DeleteExpenseClicked(val expenseId: String) : GroupDetailIntent
    data object DeleteExpenseConfirmed : GroupDetailIntent
    data object LeaveClicked : GroupDetailIntent
    data object LeaveConfirmed : GroupDetailIntent
    data object DialogDismissed : GroupDetailIntent
    data object SettleOpened : GroupDetailIntent
    data object TellPaidClicked : GroupDetailIntent
    data object SettleClosed : GroupDetailIntent
    data class ReminderClicked(val transfer: Transfer) : GroupDetailIntent
    data object DueDateClicked : GroupDetailIntent
    /** Days from today; null removes the due date. */
    data class DueDatePicked(val days: Int?) : GroupDetailIntent
    data object DueCalendarClicked : GroupDetailIntent
    /** Day chosen in the calendar, ISO yyyy-MM-dd. */
    data class DueCalendarPicked(val iso: String) : GroupDetailIntent
    data class InstapayClicked(val transfer: Transfer) : GroupDetailIntent
    data object RemindAllClicked : GroupDetailIntent
    data object BackClicked : GroupDetailIntent
    /** Member strip tap → "أعضاء وإعدادات الجروب"; closed by its back circle. */
    data object ManageOpened : GroupDetailIntent
    data object ManageClosed : GroupDetailIntent
    /** "صوّر فاتورة": open the expense form straight into the scanner. */
    data object ScanClicked : GroupDetailIntent
    /** "شارك ملخص الجروب": balances as text through the share sheet. */
    data object ShareSummaryClicked : GroupDetailIntent
}
