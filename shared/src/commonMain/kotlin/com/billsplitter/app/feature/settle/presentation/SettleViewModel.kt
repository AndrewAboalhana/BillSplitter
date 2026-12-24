/**
 * SettleViewModel — "Settle up" across all my groups.
 *
 * Every action reloads the screen from the server, so both people always see the same state. Pushes (payment claim,
 * rejection, reminder) land here through [PendingGroupOpen.settleFocus]: that group's card comes first.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settle.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.deeplink.PendingGroupOpen
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.formatCents
import com.billsplitter.app.feature.groups.domain.usecase.SendRemindersUseCase
import com.billsplitter.app.feature.settle.domain.model.ClaimResult
import com.billsplitter.app.feature.settle.domain.model.SettleGroup
import com.billsplitter.app.feature.settle.domain.model.SettleKind
import com.billsplitter.app.feature.settle.domain.model.SettleLine
import com.billsplitter.app.feature.settle.domain.usecase.BuildSettleLinesUseCase
import com.billsplitter.app.feature.settle.domain.usecase.CancelClaimUseCase
import com.billsplitter.app.feature.settle.domain.usecase.ClaimPaymentUseCase
import com.billsplitter.app.feature.settle.domain.usecase.GetSettleOverviewUseCase
import com.billsplitter.app.feature.settle.domain.usecase.MarkReceivedUseCase
import com.billsplitter.app.feature.settle.domain.usecase.NudgeClaimUseCase
import com.billsplitter.app.feature.settle.domain.usecase.RespondClaimUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class SettleViewModel(
    private val getOverview: GetSettleOverviewUseCase,
    private val buildLines: BuildSettleLinesUseCase,
    private val claimPayment: ClaimPaymentUseCase,
    private val respondClaim: RespondClaimUseCase,
    private val cancelClaim: CancelClaimUseCase,
    private val nudgeClaim: NudgeClaimUseCase,
    private val markReceived: MarkReceivedUseCase,
    private val sendReminders: SendRemindersUseCase,
    private val pending: PendingGroupOpen,
    observeUser: com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase,
) : BaseViewModel<SettleIntent, SettleUiState, SettleUiEffect>(SettleUiState()) {

    private var focusId: String? = null
    private var loadJob: Job? = null

    init {
        // Another account must never see the previous one's debts.
        viewModelScope.launch { observeUser().map { it?.id }.distinctUntilChanged().drop(1).collect { loadJob?.cancel(); setState { SettleUiState() } } }
        viewModelScope.launch {
            pending.settleFocus.filterNotNull().collect { id -> focusId = id; pending.consumeSettleFocus(); load() }
        }
    }

    override fun onIntent(intent: SettleIntent) {
        val s = uiState.value
        when (intent) {
            SettleIntent.Refresh -> load()
            SettleIntent.RetryClicked -> { setState { copy(isLoading = true, errorMessage = null) }; load() }
            SettleIntent.BackClicked -> { focusId = null; sendEffect(SettleUiEffect.Navigation.NavigateBack) }
            is SettleIntent.PayClicked -> setState { copy(paying = intent.line) }
            SettleIntent.PayConfirmed -> s.paying?.let(::pay)
            SettleIntent.CopyInstapayClicked -> s.paying?.person?.let { p ->
                p.instapayAddress?.let { sendEffect(SettleUiEffect.Ui.CopyText(it, tr("اتنسخ عنوان إنستاباي", "InstaPay address copied"))) }
            }
            // They said they paid → one tap. They didn't → ask first, because it closes the debt.
            is SettleIntent.ReceivedClicked -> if (intent.line.kind == SettleKind.Answer) answer(intent.line, true) else setState { copy(receiving = intent.line) }
            SettleIntent.ReceivedConfirmed -> s.receiving?.let { line ->
                setState { copy(receiving = null) }
                finish(line, tr("اتقفل الحساب ✅", "Settled ✅")) { markReceived(line) }
            }
            is SettleIntent.NotReceivedClicked -> answer(intent.line, false)
            is SettleIntent.RemindClicked -> remind(intent.line)
            is SettleIntent.WaitingClicked -> setState { copy(waiting = intent.line) }
            SettleIntent.NudgeClicked -> s.waiting?.let { line ->
                setState { copy(waiting = null) }
                val claim = line.claim ?: return
                act(line) {
                    nudgeClaim(claim.id).onSuccess { sent ->
                        message(if (sent) tr("اتبعت تاني لـ${line.person.name}", "Sent to ${line.person.name} again") else tr("اتبعت النهارده، جرّب بكرة", "Already sent today, try tomorrow"))
                    }
                }
            }
            SettleIntent.CancelClaimClicked -> s.waiting?.let { line ->
                setState { copy(waiting = null) }
                val claim = line.claim ?: return
                finish(line, tr("اتلغى البلاغ", "Taken back")) { cancelClaim(claim.id) }
            }
            SettleIntent.DialogDismissed -> setState { copy(paying = null, receiving = null, waiting = null) }
        }
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            getOverview()
                .onSuccess { show(it) }
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = if (cards.isEmpty() && settledNames.isEmpty()) e.toUserMessage() else null) } }
        }
    }

    private fun show(groups: List<SettleGroup>) {
        val cards = groups.map { SettleCard(it.id, it.name, it.icon, it.currency, it.myBalanceCents, buildLines(it)) }
        val open = cards.filter { it.lines.isNotEmpty() }
            .sortedBy { c -> when { c.groupId == focusId -> 0; c.lines.any { it.kind == SettleKind.Answer } -> 1; c.myBalanceCents < 0 -> 2; else -> 3 } }
        setState {
            copy(
                isLoading = false, errorMessage = null, cards = open, settledNames = cards.filter { it.lines.isEmpty() }.map { it.name },
                owedCents = groups.sumOf { it.myBalanceCents.coerceAtLeast(0L) }, oweCents = groups.sumOf { (-it.myBalanceCents).coerceAtLeast(0L) },
            )
        }
    }

    private fun pay(line: SettleLine) {
        setState { copy(paying = null) }
        act(line) {
            claimPayment(line).onSuccess { r ->
                if (r == ClaimResult.Waiting) message(tr("اتبعت لـ${line.person.name}، مستنيين التأكيد", "Sent to ${line.person.name}, waiting for them to confirm"))
                else {
                    message(tr("اتسجّلت ✅", "Recorded ✅"))
                    val cash = money(line)
                    sendEffect(SettleUiEffect.Ui.OpenWhatsApp(tr("دفعت $cash في «${line.groupName}» واتسجّلت على Split.", "I paid $cash in “${line.groupName}”. It's recorded on Split.")))
                }
            }
        }
    }

    private fun answer(line: SettleLine, received: Boolean) {
        val claim = line.claim ?: return
        finish(line, if (received) tr("اتقفل الحساب ✅", "Settled ✅") else tr("بلّغنا ${line.person.name}", "We told ${line.person.name}")) { respondClaim(claim.id, received) }
    }

    private fun remind(line: SettleLine) {
        if (line.person.isGhost) {
            val cash = money(line)
            sendEffect(SettleUiEffect.Ui.OpenWhatsApp(tr("تذكير بسيط: فاضل $cash في «${line.groupName}» على Split 🙏", "A small reminder: $cash is still open in “${line.groupName}” on Split 🙏")))
            return
        }
        act(line) {
            sendReminders(line.groupId, line.person.id).onSuccess { n ->
                message(if (n > 0) tr("اتبعت تذكير لـ${line.person.name}", "Reminder sent to ${line.person.name}") else tr("اتبعت تذكير النهارده قبل كده", "Already reminded today"))
            }
        }
    }

    private fun finish(line: SettleLine, done: String, block: suspend () -> Result<Unit>) = act(line) { block().onSuccess { message(done) } }

    /** One action at a time; success or failure, the screen is reloaded so it shows what the server has. */
    private fun act(line: SettleLine, block: suspend () -> Result<*>) {
        if (uiState.value.busyKey != null) return
        setState { copy(busyKey = line.key) }
        viewModelScope.launch {
            block().onFailure { e ->
                message(if ((e as? BackendException)?.code == "balance_changed") tr("الحساب اتغيّر، حدّثنا الأرقام", "The balance changed, we refreshed the numbers") else e.toUserMessage())
            }
            getOverview().onSuccess { show(it) }
            setState { copy(busyKey = null) }
        }
    }

    private fun message(text: String) = sendEffect(SettleUiEffect.Ui.ShowMessage(text))
    private fun money(l: SettleLine) = "${l.amountCents.formatCents()} ${if (l.currency == "EGP") tr("ج.م", "EGP") else l.currency}"
}
