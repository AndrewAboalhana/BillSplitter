/**
 * GroupDetailViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.deeplink.InviteLinks
import com.billsplitter.app.feature.groups.domain.usecase.AddGhostMemberUseCase
import com.billsplitter.app.feature.groups.domain.usecase.CreateInviteUseCase
import com.billsplitter.app.feature.groups.domain.usecase.DeleteExpenseUseCase
import com.billsplitter.app.feature.groups.domain.usecase.GetGroupDetailUseCase
import com.billsplitter.app.feature.groups.domain.usecase.LeaveGroupUseCase
import com.billsplitter.app.feature.groups.domain.usecase.ObserveActiveGroupIdUseCase
import com.billsplitter.app.feature.groups.domain.usecase.RecordSettlementUseCase
import com.billsplitter.app.feature.groups.domain.usecase.RemoveMemberUseCase
import com.billsplitter.app.feature.groups.domain.usecase.RevokeInvitesUseCase
import com.billsplitter.app.feature.groups.domain.usecase.SetGroupDueDateUseCase
import com.billsplitter.app.feature.groups.domain.usecase.SuggestSettlementsUseCase
import com.billsplitter.app.core.ui.formatCents
import com.billsplitter.app.core.ui.isoDatePlusDays
import com.billsplitter.app.core.ui.nowMs
import com.billsplitter.app.feature.groups.domain.model.Transfer
import kotlinx.coroutines.launch

class GroupDetailViewModel(
    private val observeActiveGroup: ObserveActiveGroupIdUseCase,
    private val getGroup: GetGroupDetailUseCase,
    private val scanSession: com.billsplitter.app.feature.groups.domain.GroupScanSession,
    private val addGhost: AddGhostMemberUseCase,
    private val createInvite: CreateInviteUseCase,
    private val revokeInvites: RevokeInvitesUseCase,
    private val removeMember: RemoveMemberUseCase,
    private val sendReminders: com.billsplitter.app.feature.groups.domain.usecase.SendRemindersUseCase,
    private val deleteExpense: DeleteExpenseUseCase,
    private val leaveGroup: LeaveGroupUseCase,
    private val recordSettlement: RecordSettlementUseCase,
    private val suggestSettlements: SuggestSettlementsUseCase,
    private val setDueDate: SetGroupDueDateUseCase,
    private val receiptSource: com.billsplitter.app.feature.receipt.domain.ReceiptSource,
) : BaseViewModel<GroupDetailIntent, GroupDetailUiState, GroupDetailUiEffect>(GroupDetailUiState()) {

    private val groupId: String? get() = observeActiveGroup().value

    init {
        viewModelScope.launch {
            // A different group was opened: drop the old one's data first so it never flashes.
            observeActiveGroup().collect { id ->
                setState { GroupDetailUiState() }
                if (id != null) load()
            }
        }
    }

    override fun onIntent(intent: GroupDetailIntent) {
        when (intent) {
            is GroupDetailIntent.MemberProfileClicked -> sendEffect(GroupDetailUiEffect.Navigation.ToProfile(intent.username))
            GroupDetailIntent.Refresh -> viewModelScope.launch { load(silent = uiState.value.detail != null) }
            GroupDetailIntent.RetryClicked -> viewModelScope.launch { load() }
            GroupDetailIntent.SummaryClicked -> sendEffect(GroupDetailUiEffect.Navigation.ToSummary)
            GroupDetailIntent.AddExpenseClicked -> if (!blockedReadOnly()) sendEffect(GroupDetailUiEffect.Navigation.ToAddExpense)
            GroupDetailIntent.UpgradeClicked -> sendEffect(GroupDetailUiEffect.Navigation.ToPro)
            GroupDetailIntent.ShareReceiptClicked -> shareReceipt()
            GroupDetailIntent.InviteClicked -> if (!blockedReadOnly()) invite(null)
            is GroupDetailIntent.InviteForMemberClicked -> if (!blockedReadOnly()) invite(intent.memberId)
            GroupDetailIntent.ShareInviteClicked -> shareInvite()
            GroupDetailIntent.CloseInviteClicked -> setState { copy(inviteCode = null, inviteForName = null) }
            GroupDetailIntent.RevokeInvitesClicked -> act(tr("اتلغت كل لينكات الدعوة", "All invite links revoked")) { id -> revokeInvites(id) }
            GroupDetailIntent.AddGhostClicked -> setState { copy(showAddGhost = true, ghostName = "", actionError = null) }
            is GroupDetailIntent.GhostNameChanged -> setState { copy(ghostName = intent.value, actionError = null) }
            GroupDetailIntent.GhostCancelled -> setState { copy(showAddGhost = false, actionError = null) }
            GroupDetailIntent.GhostConfirmed -> {
                val name = uiState.value.ghostName
                act(null, onSuccess = { setState { copy(showAddGhost = false, ghostName = "") } }) { id -> addGhost(id, name).map { } }
            }
            is GroupDetailIntent.SettleClicked ->
                if (uiState.value.detail?.iAmOwner == true) setState { copy(confirmSettle = intent.transfer) }
                else sendEffect(GroupDetailUiEffect.Ui.ShowMessage(tr("صاحب الجروب بس هو اللي بيسجّل التسوية", "Only the group owner can record settlements")))
            GroupDetailIntent.SettleConfirmed -> {
                val t = uiState.value.confirmSettle ?: return
                setState { copy(confirmSettle = null) }
                act(tr("اتسجّلت التسوية ✅", "Settlement recorded ✅")) { id -> recordSettlement(id, t.fromId, t.toId, t.amountCents) }
            }
            is GroupDetailIntent.RemoveMemberClicked -> {
                val m = uiState.value.detail?.members?.firstOrNull { it.id == intent.memberId } ?: return
                if (m.isGhost && m.balanceCents != 0L) setState { copy(removeBlockedId = m.id) } else setState { copy(confirmRemoveMemberId = m.id) }
            }
            GroupDetailIntent.RemoveMemberConfirmed -> {
                val member = uiState.value.confirmRemoveMemberId ?: return
                setState { copy(confirmRemoveMemberId = null) }
                var deleted = true
                act(null, onSuccess = {
                    sendEffect(GroupDetailUiEffect.Ui.ShowMessage(
                        if (deleted) tr("اتشال من الجروب", "Removed from the group")
                        else tr("خرج من الجروب، واسمه فاضل علشان عليه/ليه مصروفات في الحساب", "Removed; their name stays because the balances include their expenses"),
                    ))
                }) { id -> removeMember(id, member).map { deleted = it } }
            }
            is GroupDetailIntent.DeleteExpenseClicked -> setState { copy(confirmDeleteExpenseId = intent.expenseId) }
            GroupDetailIntent.DeleteExpenseConfirmed -> {
                val expense = uiState.value.confirmDeleteExpenseId ?: return
                setState { copy(confirmDeleteExpenseId = null) }
                act(tr("اتمسح المصروف", "Expense deleted")) { _ -> deleteExpense(expense) }
            }
            GroupDetailIntent.LeaveClicked -> setState { copy(confirmLeave = true) }
            GroupDetailIntent.LeaveConfirmed -> leave()
            GroupDetailIntent.DialogDismissed -> setState {
                copy(confirmLeave = false, confirmRemoveMemberId = null, removeBlockedId = null, confirmDeleteExpenseId = null, confirmSettle = null, showDueDialog = false, dueCalendar = false)
            }
            GroupDetailIntent.TellPaidClicked -> uiState.value.detail?.let { sendEffect(GroupDetailUiEffect.Navigation.ToSettle(it.id)) }
            GroupDetailIntent.SettleOpened -> setState { copy(view = GroupView.Settle, removeBlockedId = null) }
            GroupDetailIntent.SettleClosed -> setState { copy(view = GroupView.Overview) }
            GroupDetailIntent.ManageOpened -> setState { copy(view = GroupView.Manage) }
            GroupDetailIntent.ShareSummaryClicked -> uiState.value.detail?.let { d ->
                val cur = if (d.currency == "EGP") tr("ج.م", "EGP") else d.currency
                val lines = d.members.joinToString("\n") { m ->
                    val b = m.balanceCents
                    "• ${m.name}: " + when { b > 0 -> tr("ليه ${b.formatCents()} $cur", "is owed ${b.formatCents()} $cur"); b < 0 -> tr("عليه ${(-b).formatCents()} $cur", "owes ${(-b).formatCents()} $cur"); else -> tr("متسوّي", "settled") }
                }
                val due = d.dueDate?.let { tr("\nميعاد التسوية: $it", "\nSettle-up date: $it") }.orEmpty()
                sendEffect(GroupDetailUiEffect.Ui.ShareText(tr("ملخص جروب \"${d.name}\" 🧾\n", "Group \"${d.name}\" summary 🧾\n") + lines + due + "\n— Split"))
            }
            GroupDetailIntent.ManageClosed -> setState { copy(view = GroupView.Overview) }
            GroupDetailIntent.ScanClicked -> { scanSession.scanOnOpen.value = true; sendEffect(GroupDetailUiEffect.Navigation.ToAddExpense) }
            is GroupDetailIntent.ReminderClicked -> remind(intent.transfer)
            GroupDetailIntent.RemindAllClicked -> remindAll()
            GroupDetailIntent.DueDateClicked -> if (uiState.value.detail?.iAmOwner == true) setState { copy(showDueDialog = true, dueCalendar = detail?.dueDate == null) }
            GroupDetailIntent.DueCalendarClicked -> setState { copy(dueCalendar = true) }
            is GroupDetailIntent.DueCalendarPicked -> pickDue(intent.iso)
            is GroupDetailIntent.DueDatePicked -> {
                val days = intent.days
                setState { copy(showDueDialog = false) }
                val iso = days?.let { isoDatePlusDays(nowMs(), it) }
                act(if (iso == null) tr("اتشال موعد التسوية", "Settlement date removed") else tr("اتحدد موعد التسوية", "Settlement date set")) { id -> setDueDate(id, iso) }
            }
            is GroupDetailIntent.InstapayClicked -> instapay(intent.transfer)
            GroupDetailIntent.BackClicked -> {
                if (uiState.value.view != GroupView.Overview) setState { copy(view = GroupView.Overview) }
                else sendEffect(GroupDetailUiEffect.Navigation.NavigateBack)
            }
        }
    }

    private suspend fun load(silent: Boolean = false) {
        val id = groupId ?: return
        if (!silent) setState { copy(isLoading = true, errorMessage = null) }
        getGroup(id)
            .onSuccess { d -> setState { copy(isLoading = false, detail = d, errorMessage = null, transfers = suggestSettlements(d.members)) } }
            .onFailure { e -> setState { copy(isLoading = false, errorMessage = if (silent && detail != null) null else e.toUserMessage()) } }
    }

    /** Runs a write against the active group, then reloads. Failures show as an inline error, never crash. */
    private fun act(
        successMessage: String?,
        onSuccess: () -> Unit = {},
        block: suspend (String) -> Result<Unit>,
    ) {
        val id = groupId ?: return
        if (uiState.value.isBusy) return
        viewModelScope.launch {
            setState { copy(isBusy = true, actionError = null) }
            block(id)
                .onSuccess {
                    onSuccess()
                    setState { copy(isBusy = false) }
                    if (successMessage != null) sendEffect(GroupDetailUiEffect.Ui.ShowMessage(successMessage))
                    load(silent = true)
                }
                .onFailure { e -> setState { copy(isBusy = false, actionError = e.toUserMessage()) } }
        }
    }

    private fun invite(memberId: String?) {
        val id = groupId ?: return
        if (uiState.value.isBusy) return
        viewModelScope.launch {
            setState { copy(isBusy = true, actionError = null) }
            createInvite(id, memberId)
                .onSuccess { code ->
                    val forName = memberId?.let { m -> uiState.value.detail?.members?.firstOrNull { it.id == m }?.name }
                    setState { copy(isBusy = false, inviteCode = code, inviteForName = forName) }
                }
                .onFailure { e -> setState { copy(isBusy = false, actionError = e.toUserMessage()) } }
        }
    }

    private fun instapay(t: Transfer) {
        val d = uiState.value.detail ?: return
        val to = d.members.firstOrNull { it.id == t.toId } ?: return
        val address = to.instapayAddress
        if (address == null) {
            sendEffect(GroupDetailUiEffect.Ui.ShowMessage(tr("${to.name} لسه ماحطش عنوان InstaPay", "${to.name} hasn't added an InstaPay address yet")))
        } else {
            sendEffect(GroupDetailUiEffect.Ui.CopyText(address, tr("اتنسخ عنوان InstaPay لـ ${to.name}. ابعتله ${t.amountCents.formatCents()}", "Copied ${to.name}'s InstaPay address. Send them ${t.amountCents.formatCents()}"), openInstapay = true))
        }
    }

    private fun pickDue(iso: String) {
        setState { copy(showDueDialog = false, dueCalendar = false) }
        act(tr("اتحدد موعد التسوية", "Settlement date set")) { id -> setDueDate(id, iso) }
    }

    /** Push reminder to the payer; name-only members (no account) or already reminded today → share-sheet text. */
    private fun remind(t: Transfer) {
        val d = uiState.value.detail ?: return
        val from = d.members.firstOrNull { it.id == t.fromId }
        val cur = if (d.currency == "EGP") tr("ج.م", "EGP") else d.currency
        val text = tr("تذكير بسيط: عليك ${t.amountCents.formatCents()} $cur في جروب \"${d.name}\" يا ${from?.name.orEmpty()} 🙏", "Friendly reminder: you owe ${t.amountCents.formatCents()} $cur in the group \"${d.name}\", ${from?.name.orEmpty()} 🙏")
        if (from == null || from.isGhost) { sendEffect(GroupDetailUiEffect.Ui.ShareText(text)); return }
        viewModelScope.launch {
            val sent = sendReminders(d.id, from.id).getOrDefault(0)
            if (sent > 0) sendEffect(GroupDetailUiEffect.Ui.ShowMessage(tr("اتبعت تذكير لـ${from.name}", "Reminder sent to ${from.name}")))
            else sendEffect(GroupDetailUiEffect.Ui.ShowMessage(tr("فكّرته النهارده قبل كده", "Already reminded today")))
        }
    }

    /** Push reminders to everyone who owes; name-only debtors still get the share-sheet summary. */
    private fun remindAll() {
        val s = uiState.value
        val d = s.detail ?: return
        if (s.transfers.isEmpty()) return
        viewModelScope.launch {
            val sent = sendReminders(d.id, null).getOrDefault(0)
            sendEffect(GroupDetailUiEffect.Ui.ShowMessage(
                if (sent > 0) tr("اتبعت تذكير لـ$sent", "Sent $sent reminder(s)") else tr("مفيش حد جديد يتفكّر النهارده", "Nobody new to remind today"),
            ))
            val ghosts = s.transfers.filter { t -> d.members.firstOrNull { it.id == t.fromId }?.isGhost == true }
            if (ghosts.isNotEmpty()) {
                val cur = if (d.currency == "EGP") tr("ج.م", "EGP") else d.currency
                val lines = ghosts.joinToString("\n") { t ->
                    val from = d.members.firstOrNull { it.id == t.fromId }?.name.orEmpty()
                    val to = d.members.firstOrNull { it.id == t.toId }?.name.orEmpty()
                    "• $from ← $to: ${t.amountCents.formatCents()} $cur"
                }
                sendEffect(GroupDetailUiEffect.Ui.ShareText(tr("تذكير بسيط من جروب \"${d.name}\" 🙏\n$lines", "Friendly reminder from the group \"${d.name}\" 🙏\n$lines")))
            }
        }
    }

    private fun shareInvite() {
        val s = uiState.value
        val code = s.inviteCode ?: return
        val groupName = s.detail?.name ?: return
        sendEffect(GroupDetailUiEffect.Ui.ShareText(InviteLinks.shareText(groupName, code)))
    }

    private fun leave() {
        val id = groupId ?: return
        viewModelScope.launch {
            setState { copy(confirmLeave = false, isBusy = true, actionError = null) }
            leaveGroup(id)
                .onSuccess {
                    setState { copy(isBusy = false) }
                    sendEffect(GroupDetailUiEffect.Navigation.NavigateBack)
                }
                .onFailure { e -> setState { copy(isBusy = false, actionError = e.toUserMessage()) } }
        }
    }

    /** Group as a themed receipt (latest expenses) → Receipt Studio. Read-only groups can still share what they hold. */
    private fun shareReceipt() {
        val d = uiState.value.detail ?: return
        receiptSource.override.value = com.billsplitter.app.feature.receipt.domain.model.ReceiptData(
            lines = d.expenses.take(8).map { com.billsplitter.app.feature.receipt.domain.model.ReceiptLine(it.title, it.amountCents.formatCents()) },
            total = d.expenses.sumOf { it.amountCents }.formatCents(),
            currency = if (d.currency == "EGP") tr("ج.م", "EGP") else d.currency,
            title = d.name,
            meta = tr("${d.members.size} أعضاء · ${d.expenses.size} مصاريف", "${d.members.size} members · ${d.expenses.size} expenses"),
            number = com.billsplitter.app.feature.receipt.domain.model.receiptNumber(com.billsplitter.app.core.ui.nowMs()),
        )
        receiptSource.caption.value = d.name
        sendEffect(GroupDetailUiEffect.Navigation.ToReceiptStudio)
    }

    /** Pro lapsed: the server rejects writes (group_read_only); tell the user why before they try. */
    private fun blockedReadOnly(): Boolean {
        if (uiState.value.detail?.writable != false) return false
        sendEffect(GroupDetailUiEffect.Ui.ShowMessage(tr("الجروب ده للقراءة بس — جدّد Pro علشان تعدّل فيه", "This group is read-only — renew Pro to edit it")))
        return true
    }
}
