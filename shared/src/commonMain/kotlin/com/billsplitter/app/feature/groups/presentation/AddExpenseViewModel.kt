/**
 * AddExpenseViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.ui.toCentsOrZero
import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.usecase.ResetBillUseCase
import kotlin.math.roundToLong
import com.billsplitter.app.feature.groups.domain.GroupScanSession
import com.billsplitter.app.feature.groups.domain.usecase.AddExpenseUseCase
import com.billsplitter.app.feature.groups.domain.usecase.GetGroupDetailUseCase
import com.billsplitter.app.feature.groups.domain.usecase.ObserveActiveGroupIdUseCase
import kotlinx.coroutines.launch

class AddExpenseViewModel(
    private val observeActiveGroup: ObserveActiveGroupIdUseCase,
    private val getGroup: GetGroupDetailUseCase,
    private val addExpense: AddExpenseUseCase,
    private val scanSession: GroupScanSession,
    private val resetBill: ResetBillUseCase,
    private val observeBill: com.billsplitter.app.feature.bill.domain.usecase.ObserveBillUseCase,
    private val restoreBill: com.billsplitter.app.feature.bill.domain.usecase.RestoreBillUseCase,
    private val prepareDraft: com.billsplitter.app.feature.groups.domain.usecase.PrepareItemDraftUseCase,
    private val buildItemSplit: com.billsplitter.app.feature.groups.domain.usecase.BuildItemSplitUseCase,
    private val itemNamesOf: com.billsplitter.app.feature.groups.domain.usecase.ItemNamesByMemberUseCase,
    private val calculateShares: com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase,
    private val buildParts: com.billsplitter.app.feature.groups.domain.usecase.BuildExpensePartsUseCase,
) : BaseViewModel<AddExpenseIntent, AddExpenseUiState, AddExpenseUiEffect>(AddExpenseUiState()) {

    /**
     * This expense's receipt with who is on what. The shared bill is overwritten by every scan, so the form keeps its own
     * copy; it only goes away when the form restarts or a new receipt with items replaces it.
     */
    private var draft: Bill? = null
    /** The item screen was opened on [draft] (not through the scanner), so an empty bill means "all items deleted". */
    private var editingDraft = false

    override fun onIntent(intent: AddExpenseIntent) {
        when (intent) {
            AddExpenseIntent.Started -> when {
                scanSession.active.value -> resumeAfterScan()
                scanSession.scanOnOpen.value -> { scanSession.scanOnOpen.value = false; load(); onIntent(AddExpenseIntent.ScanClicked) }
                else -> load()
            }
            AddExpenseIntent.RetryClicked -> load()
            AddExpenseIntent.ScanClicked -> if (uiState.value.hasItemSplit) setState { copy(confirmRescan = true) } else openScanner(uiState.value.byItems)
            AddExpenseIntent.RescanConfirmed -> { setState { copy(confirmRescan = false) }; openScanner(uiState.value.byItems) }
            AddExpenseIntent.RescanDismissed -> setState { copy(confirmRescan = false) }
            AddExpenseIntent.ItemSplitClicked -> when {
                uiState.value.byItems -> Unit
                uiState.value.itemSplits != null -> setState { copy(byItems = true, amountText = itemSplits.orEmpty().values.sum().asAmount(), formError = null) }
                draft != null -> openDraft()
                else -> openScanner(byItems = true)
            }
            AddExpenseIntent.EqualSplitClicked -> setState { copy(byItems = false, formError = null) }
            AddExpenseIntent.EditItemSplitClicked -> if (draft != null) openDraft() else openScanner(byItems = true)
            is AddExpenseIntent.TitleChanged -> setState { copy(title = intent.value, formError = null) }
            // By items the amount is the sum of the items: it changes in the item split only.
            is AddExpenseIntent.AmountChanged -> if (!uiState.value.byItems) setState { copy(amountText = intent.value.filter { it.isDigit() || it == '.' }.take(12), formError = null) }
            is AddExpenseIntent.PayerSelected -> setState { copy(paidById = intent.memberId, formError = null) }
            AddExpenseIntent.MultiPayerToggled -> setState { copy(multiPayer = !multiPayer, payerAmounts = emptyMap(), formError = null) }
            is AddExpenseIntent.PayerAmountChanged -> setState { copy(payerAmounts = payerAmounts + (intent.memberId to intent.value), formError = null) }
            is AddExpenseIntent.ParticipantToggled -> setState {
                copy(participantIds = if (intent.memberId in participantIds) participantIds - intent.memberId else participantIds + intent.memberId, formError = null)
            }
            AddExpenseIntent.SelectAllClicked -> setState { copy(participantIds = members.map { it.id }.toSet(), formError = null) }
            AddExpenseIntent.SaveClicked -> save()
            AddExpenseIntent.DuplicateConfirmed -> { setState { copy(duplicateOf = null) }; save(allowDuplicate = true) }
            AddExpenseIntent.DuplicateDismissed -> setState { copy(duplicateOf = null) }
            AddExpenseIntent.BackClicked -> sendEffect(AddExpenseUiEffect.Navigation.NavigateBack)
        }
    }

    private fun members() = uiState.value.members.map { com.billsplitter.app.feature.groups.domain.SplitPerson(it.id, it.name, it.isMe, it.avatarUrl) }

    private fun startSession(byItems: Boolean) {
        scanSession.scannedAmount.value = null
        scanSession.itemSplit.value = null
        scanSession.members.value = members()
        scanSession.splitByItems.value = byItems
        scanSession.active.value = true
    }

    /** A new receipt. [draft] stays until that receipt really has items, so backing out loses nothing. */
    private fun openScanner(byItems: Boolean) {
        editingDraft = false
        resetBill()
        startSession(byItems)
        sendEffect(AddExpenseUiEffect.Navigation.ToScan)
    }

    private fun openDraft() {
        val bill = draft ?: return
        editingDraft = true
        restoreBill(prepareDraft(bill, members()))
        startSession(byItems = true)
        sendEffect(AddExpenseUiEffect.Navigation.ToAssign)
    }

    /** Back from the scanner or the item split: keep the form as is and take what was done there. */
    private fun resumeAfterScan() {
        val itemMode = scanSession.splitByItems.value
        val finished = scanSession.itemSplit.value != null
        val amount = scanSession.scannedAmount.value
        scanSession.active.value = false
        scanSession.splitByItems.value = false
        scanSession.itemSplit.value = null
        scanSession.scannedAmount.value = null
        val bill = observeBill().value
        when {
            itemMode && bill.items.isEmpty() -> if (editingDraft) { draft = null; showDraft(null, finished = false) }
            itemMode -> { draft = bill; showDraft(bill, finished = finished) }
            amount != null -> {
                // Scanned as one amount; the items are kept so "by items" later doesn't need (or cost) another scan.
                draft = bill.takeIf { it.items.isNotEmpty() }
                showDraft(draft, finished = false)
                setState { copy(byItems = false, amountText = amount, title = title.ifBlank { tr("فاتورة", "Receipt") }) }
            }
        }
        editingDraft = false
    }

    /**
     * Mirrors [bill] into the form. A complete split switches "by items" on (with "تمام" or plain back); an unfinished one
     * keeps the current way. [finished] = "تمام" was tapped, so an empty result needs an explanation.
     */
    private fun showDraft(bill: Bill?, finished: Boolean) {
        if (bill == null) { setState { copy(byItems = false, itemSplits = null, itemNames = emptyMap(), itemCount = 0, itemsLeft = 0, hasItemSplit = false, formError = null) }; return }
        val left = bill.items.size - bill.assignedCount
        val split = if (left == 0) buildItemSplit(bill).takeIf { it.splits.isNotEmpty() } else null
        setState {
            val items = split != null || byItems
            copy(
                byItems = items, itemSplits = split?.splits, itemNames = itemNamesOf(bill), itemCount = bill.items.size, itemsLeft = left,
                hasItemSplit = bill.items.any { bill.peopleOn(it).isNotEmpty() },
                amountText = when { !items -> amountText; split != null -> split.totalCents.asAmount(); else -> (calculateShares.totals(bill).total * 100).roundToLong().asAmount() },
                title = if (items) title.ifBlank { tr("فاتورة", "Receipt") } else title,
                formError = if (finished && split == null) tr("مفيش صنف اتوزّع على حد — وزّع الأصناف على الأشخاص", "No item is assigned to anyone — assign the items to people") else null,
            )
        }
    }

    private fun Long.asAmount() = "${this / 100}.${(this % 100).toString().padStart(2, '0')}"

    private fun load() {
        val id = observeActiveGroup().value ?: return sendEffect(AddExpenseUiEffect.Navigation.NavigateBack)
        draft = null; editingDraft = false
        viewModelScope.launch {
            setState { AddExpenseUiState(isLoading = true) }
            getGroup(id)
                .onSuccess { d ->
                    setState {
                        copy(
                            isLoading = false, groupName = d.name, members = d.members,
                            paidById = d.myMemberId, participantIds = d.members.map { it.id }.toSet(),
                        )
                    }
                }
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage()) } }
        }
    }

    private fun save(allowDuplicate: Boolean = false) {
        val s = uiState.value
        val id = observeActiveGroup().value ?: return
        if (s.isSaving) return
        val itemSplits = if (s.byItems) s.itemSplits else null
        if (s.byItems && itemSplits == null) {
            setState { copy(formError = tr("فيه أصناف لسه من غير حد. دوس «عدّل التوزيع» وكمّلها.", "Some items still have nobody. Tap “Edit the split” to finish.")) }
            return
        }
        val parts = if (itemSplits != null) draft?.let { buildParts(it, itemSplits) }.orEmpty() else emptyList()
        viewModelScope.launch {
            setState { copy(isSaving = true, formError = null) }
            val payers = if (s.multiPayer) s.payerAmounts.mapValues { it.value.toCentsOrZero() }.filterValues { it > 0 } else null
            addExpense(id, s.title, s.amountText, s.paidById, itemSplits?.keys?.toList() ?: s.members.map { it.id }.filter { it in s.participantIds }, itemSplits, payers, allowDuplicate, parts)
                .onSuccess {
                    setState { copy(isSaving = false) }
                    sendEffect(AddExpenseUiEffect.Navigation.NavigateBack)
                }
                .onFailure { e ->
                    val dup = (e as? com.billsplitter.app.core.backend.BackendException)?.takeIf { it.code == "possible_duplicate" }
                    if (dup != null) setState { copy(isSaving = false, duplicateOf = (dup.body?.get("title") as? kotlinx.serialization.json.JsonPrimitive)?.content.orEmpty()) }
                    else setState { copy(isSaving = false, formError = e.toUserMessage()) }
                }
        }
    }
}
