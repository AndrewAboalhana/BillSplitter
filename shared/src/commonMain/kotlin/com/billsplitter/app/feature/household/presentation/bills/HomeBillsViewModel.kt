/**
 * HomeBillsViewModel — «فواتير البيت» of the open group. Money moves nowhere: this only records who paid. Every write waits for the server, then the bills are read again.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.bills

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.isoDatePlusDays
import com.billsplitter.app.core.ui.shortDay
import com.billsplitter.app.core.ui.toCentsOrZero
import com.billsplitter.app.core.ui.toInputText
import com.billsplitter.app.feature.groups.domain.usecase.ObserveActiveGroupIdUseCase
import com.billsplitter.app.feature.household.domain.HomeSession
import com.billsplitter.app.feature.household.domain.HomeStart
import com.billsplitter.app.feature.household.domain.model.HomeBillDraft
import com.billsplitter.app.feature.household.domain.model.NudgeTime
import com.billsplitter.app.feature.household.domain.model.PayResult
import com.billsplitter.app.feature.household.domain.model.epochDay
import com.billsplitter.app.feature.household.domain.repository.HomeBillsRepository
import com.billsplitter.app.feature.household.domain.repository.HomeCatalogRepository
import com.billsplitter.app.feature.household.domain.repository.ShoppingRepository
import com.billsplitter.app.feature.household.presentation.Face
import com.billsplitter.app.feature.household.presentation.HomeToast
import com.billsplitter.app.feature.household.presentation.joinNames
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class HomeBillsViewModel(
    private val repository: HomeBillsRepository,
    private val shopping: ShoppingRepository,
    private val catalogRepository: HomeCatalogRepository,
    private val activeGroup: ObserveActiveGroupIdUseCase,
    private val session: HomeSession,
) : BaseViewModel<HomeBillsIntent, HomeBillsUiState, HomeBillsUiEffect>(HomeBillsUiState()) {

    private var groupId: String? = null
    private var shown = false
    private var loadJob: Job? = null
    private var toastJob: Job? = null
    private var undo: (() -> Unit)? = null
    private var toastId = 0
    private val state get() = uiState.value

    init {
        viewModelScope.launch { val c = catalogRepository.catalog(); setState { copy(catalog = c) } }
        viewModelScope.launch {
            activeGroup().collect { id ->
                if (id != groupId) { groupId = id; loadJob?.cancel(); setState { HomeBillsUiState(catalog = catalog, name = homeName(id)) }; if (shown) load() }
            }
        }
        viewModelScope.launch { shopping.homes.collect { setState { copy(name = homeName(groupId).ifEmpty { name }) } } }
    }

    private fun homeName(id: String?) = shopping.homes.value?.firstOrNull { it.groupId == id }?.name.orEmpty()

    override fun onIntent(intent: HomeBillsIntent) {
        when (intent) {
            HomeBillsIntent.Refresh -> { shown = true; load() }
            HomeBillsIntent.Hidden -> shown = false
            HomeBillsIntent.BackClicked -> sendEffect(HomeBillsUiEffect.Navigation.NavigateBack)
            HomeBillsIntent.TurnOnClicked -> write({ shopping.setHome(it, true) })
            HomeBillsIntent.ToastClicked -> { val u = undo; closeToast(); u?.invoke() }
            HomeBillsIntent.SheetClosed -> setState { copy(sheet = null) }

            HomeBillsIntent.AddClicked -> setState { copy(sheet = BillSheet.Kinds) }
            is HomeBillsIntent.KindPicked -> newBill(intent.kind)
            is HomeBillsIntent.BillClicked -> setState { copy(sheet = BillSheet.Info(intent.id)) }

            is HomeBillsIntent.EditClicked -> edit(intent.id)
            is HomeBillsIntent.AmountChanged -> sheet<BillSheet.Edit> { copy(amount = intent.text) }
            is HomeBillsIntent.PersonToggled -> sheet<BillSheet.Edit> { copy(draft = draft.copy(people = if (intent.memberId in draft.people) draft.people - intent.memberId else draft.people + intent.memberId)) }
            is HomeBillsIntent.DayMoved -> sheet<BillSheet.Edit> { copy(draft = draft.copy(due = moved(draft.due, intent.days))) }
            is HomeBillsIntent.DraftChanged -> sheet<BillSheet.Edit> { copy(draft = intent.change(draft)) }
            HomeBillsIntent.SaveClicked -> save()
            HomeBillsIntent.RemoveClicked -> remove()

            is HomeBillsIntent.PayClicked -> pay(intent.id)
            is HomeBillsIntent.PayAmountChanged -> sheet<BillSheet.Pay> { copy(amount = intent.text) }
            is HomeBillsIntent.Paid -> paid(intent.split)
            is HomeBillsIntent.ClaimClicked -> claim(intent.id)
            is HomeBillsIntent.RemindClicked -> if (state.bill(intent.id)?.nudgedToday == true) toast(tr("بعتنا تذكير النهارده", "A reminder went out today"), tr("مرة واحدة في اليوم لكل فاتورة", "Once a day for each bill")) else setState { copy(sheet = BillSheet.Remind(intent.id)) }
            is HomeBillsIntent.RemindTimePicked -> sheet<BillSheet.Remind> { copy(time = intent.time) }
            is HomeBillsIntent.RemindTextPicked -> sheet<BillSheet.Remind> { copy(polite = intent.polite) }
            HomeBillsIntent.RemindSent -> remind()
        }
    }

    private inline fun <reified T : BillSheet> sheet(crossinline change: T.() -> T) = setState { (sheet as? T)?.let { copy(sheet = it.change()) } ?: this }

    /* ───────── Server ───────── */

    private fun load() { loadJob?.cancel(); loadJob = viewModelScope.launch { reload() } }

    private suspend fun reload() {
        val id = groupId ?: return
        repository.bills(id).onSuccess { b -> if (id == groupId) { setState { copy(isLoading = false, errorMessage = null, bills = b) }; begin() } }
            .onFailure { e -> if (id == groupId) setState { copy(isLoading = false, errorMessage = if (bills == null) e.toUserMessage() else null) } }
    }

    /** «دفعتها» pressed on the Home card or a notification. */
    private fun begin() { (session.start.value as? HomeStart.Pay)?.let { session.start.value = null; pay(it.billId) } }

    private fun <T> write(block: suspend (groupId: String) -> Result<T>, onDone: (T) -> Unit = {}) {
        val id = groupId ?: return; if (state.isBusy) return
        setState { copy(isBusy = true) }
        viewModelScope.launch {
            block(id).onSuccess { onDone(it) }.onFailure { toast(it.toUserMessage()) }
            reload(); setState { copy(isBusy = false) }
            shopping.overview() // tab badge + Home card
        }
    }

    /* ───────── Edit ───────── */

    private fun moved(iso: String, days: Int): String { val today = state.bills?.today ?: iso; return isoDatePlusDays(epochDay(iso) * DAY, days).let { if (it < today) today else it } }

    private fun newBill(kind: String) {
        val b = state.bills ?: return; val k = state.catalog?.bill(kind) ?: return
        val draft = HomeBillDraft(kind = kind, name = k.name, due = isoDatePlusDays(epochDay(b.today) * DAY, 5), people = listOfNotNull(b.me?.id))
        setState { copy(sheet = BillSheet.Edit(draft, "")) }
    }

    private fun edit(id: String) {
        val b = state.bill(id) ?: return
        setState { copy(sheet = BillSheet.Edit(HomeBillDraft(b.id, b.kind, title(b.kind, b.name), b.cents, b.due, b.monthly, b.shared, b.onlyUs, b.autoRemind, b.people), b.cents.asInput())) }
    }

    private fun save() {
        val s = state.sheet as? BillSheet.Edit ?: return
        if (s.draft.people.isEmpty() || s.draft.name.isBlank()) return
        val draft = s.draft.copy(name = s.draft.name.trim(), cents = s.amount.toCentsOrZero().takeIf { it > 0 }, shared = s.draft.shared && s.draft.people.size > 1)
        write({ repository.save(it, draft) }) { setState { copy(sheet = null) }; toast(if (draft.id == null) tr("${draft.name} اتضافت", "${draft.name} added") else tr("اتحفظت", "Saved"), if (draft.id == null) tr("ميعادها ${shortDay(draft.due)}", "Due ${shortDay(draft.due)}") else null) }
    }

    private fun remove() {
        val s = state.sheet as? BillSheet.Edit ?: return; val id = s.draft.id ?: return
        write({ repository.remove(id, false) }) { setState { copy(sheet = null) }; toast(tr("شلنا ${s.draft.name}", "${s.draft.name} removed"), action = tr("رجّعها", "Undo")) { write({ repository.remove(id, true) }) } }
    }

    /* ───────── Pay, claim, remind ───────── */

    private fun pay(id: String) {
        val b = state.bill(id) ?: return; val me = state.me ?: return
        setState { copy(sheet = BillSheet.Pay(id, b.owedBy(me).asInput())) }
    }

    private fun paid(split: Boolean) {
        val s = state.sheet as? BillSheet.Pay ?: return; val b = state.bill(s.billId) ?: return; val cents = s.amount.toCentsOrZero(); if (cents <= 0) return
        write({ repository.pay(b.id, b.cycle, cents, split) }) { r: PayResult ->
            setState { copy(sheet = null) }
            val next = r.nextDue
            toast(
                if (r.closed) tr("${state.title(b.kind, b.name)} اتدفعت", "${state.title(b.kind, b.name)} is paid") else tr("سجّلنا نصيبك", "Your share is saved"),
                when { split -> tr("واتقسمت في المصروفات", "And split in Expenses"); next != null -> tr("الجاية ${shortDay(next)}", "Next one ${shortDay(next)}"); else -> null },
            )
        }
    }

    private fun claim(id: String) {
        val b = state.bill(id) ?: return; val me = state.bills?.me ?: return; val on = b.claimedBy != me.id
        val others = b.people.filter { it != me.id }.mapNotNull { state.bills?.member(it)?.name }
        write({ repository.claim(b.id, b.cycle, on) }) {
            setState { copy(sheet = null) }
            if (on) toast(if (others.isEmpty()) tr("تمام، إنت هتدفعها", "OK, you're paying it") else tr("${joinNames(others)} عرفوا إنك هتدفعها", "${joinNames(others)} know you're paying it"), tr("ومش هنفكّر حد غيرك", "Only you get reminders now"), Face(me.userId ?: me.id, me.name, me.avatarUrl))
        }
    }

    private fun remind() {
        val s = state.sheet as? BillSheet.Remind ?: return; val b = state.bill(s.billId) ?: return
        val who = joinNames(b.waiting.filter { it != state.me }.mapNotNull { state.bills?.member(it)?.name })
        write({ repository.nudge(b.id, s.time, s.polite) }) {
            setState { copy(sheet = null) }
            toast(if (s.time == NudgeTime.Now) tr("بعتنا لـ $who", "Sent to $who") else tr("هنبعت لـ $who في ميعاده", "$who will get it on time"))
        }
    }

    private fun toast(text: String, caption: String? = null, face: Face? = null, action: String? = null, onAction: (() -> Unit)? = null) {
        toastJob?.cancel(); undo = onAction; toastId++
        setState { copy(toast = HomeToast(toastId, text, caption, face, action)) }
        toastJob = viewModelScope.launch { delay(4_500); closeToast() }
    }
    private fun closeToast() { undo = null; setState { copy(toast = null) } }

    private companion object { const val DAY = 86_400_000L }
}

private fun Long?.asInput(): String = this?.let { (it / 100.0).toInputText() }.orEmpty()
