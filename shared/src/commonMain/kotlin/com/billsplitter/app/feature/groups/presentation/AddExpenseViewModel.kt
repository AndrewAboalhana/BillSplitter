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
import com.billsplitter.app.feature.bill.domain.usecase.ResetBillUseCase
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
) : BaseViewModel<AddExpenseIntent, AddExpenseUiState, AddExpenseUiEffect>(AddExpenseUiState()) {

    override fun onIntent(intent: AddExpenseIntent) {
        when (intent) {
            AddExpenseIntent.Started -> when {
                scanSession.active.value -> resumeAfterScan()
                scanSession.scanOnOpen.value -> { scanSession.scanOnOpen.value = false; load(); onIntent(AddExpenseIntent.ScanClicked) }
                else -> load()
            }
            AddExpenseIntent.RetryClicked -> load()
            AddExpenseIntent.ScanClicked -> {
                resetBill()
                scanSession.scannedAmount.value = null
                scanSession.active.value = true
                sendEffect(AddExpenseUiEffect.Navigation.ToScan)
            }
            AddExpenseIntent.ItemSplitClicked -> {
                resetBill()
                scanSession.scannedAmount.value = null
                scanSession.itemSplit.value = null
                scanSession.members.value = uiState.value.members.map { com.billsplitter.app.feature.groups.domain.SplitPerson(it.id, it.name) }
                scanSession.splitByItems.value = true
                scanSession.active.value = true
                sendEffect(AddExpenseUiEffect.Navigation.ToScan)
            }
            is AddExpenseIntent.TitleChanged -> setState { copy(title = intent.value, formError = null) }
            is AddExpenseIntent.AmountChanged -> setState { copy(amountText = intent.value.filter { it.isDigit() || it == '.' }.take(12), itemSplits = null, formError = null) }
            is AddExpenseIntent.PayerSelected -> setState { copy(paidById = intent.memberId, formError = null) }
            AddExpenseIntent.MultiPayerToggled -> setState { copy(multiPayer = !multiPayer, payerAmounts = emptyMap(), formError = null) }
            is AddExpenseIntent.PayerAmountChanged -> setState { copy(payerAmounts = payerAmounts + (intent.memberId to intent.value), formError = null) }
            is AddExpenseIntent.ParticipantToggled -> setState {
                copy(participantIds = if (intent.memberId in participantIds) participantIds - intent.memberId else participantIds + intent.memberId, itemSplits = null, formError = null)
            }
            AddExpenseIntent.SelectAllClicked -> setState { copy(participantIds = members.map { it.id }.toSet(), itemSplits = null, formError = null) }
            AddExpenseIntent.SaveClicked -> save()
            AddExpenseIntent.DuplicateConfirmed -> { setState { copy(duplicateOf = null) }; save(allowDuplicate = true) }
            AddExpenseIntent.DuplicateDismissed -> setState { copy(duplicateOf = null) }
            AddExpenseIntent.BackClicked -> sendEffect(AddExpenseUiEffect.Navigation.NavigateBack)
        }
    }

    /** Back from the scanner: keep the form as is, fill the amount (and a default title) if a scan finished. */
    private fun resumeAfterScan() {
        scanSession.active.value = false
        scanSession.splitByItems.value = false
        val split = scanSession.itemSplit.value
        if (split != null) {
            scanSession.itemSplit.value = null
            if (split.splits.isEmpty()) {
                setState { copy(formError = tr("مفيش صنف اتوزّع على حد — وزّع الأصناف على الأشخاص", "No item is assigned to anyone — assign the items to people")) }
                return
            }
            val c = split.totalCents
            setState {
                copy(
                    amountText = "${c / 100}.${(c % 100).toString().padStart(2, '0')}", title = title.ifBlank { tr("فاتورة", "Receipt") },
                    itemSplits = split.splits, participantIds = split.splits.keys, formError = null,
                )
            }
            return
        }
        val amount = scanSession.scannedAmount.value ?: return
        scanSession.scannedAmount.value = null
        setState { copy(amountText = amount, title = title.ifBlank { tr("فاتورة", "Receipt") }, formError = null) }
    }

    private fun load() {
        val id = observeActiveGroup().value ?: return sendEffect(AddExpenseUiEffect.Navigation.NavigateBack)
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
        viewModelScope.launch {
            setState { copy(isSaving = true, formError = null) }
            val payers = if (s.multiPayer) s.payerAmounts.mapValues { it.value.toCentsOrZero() }.filterValues { it > 0 } else null
            addExpense(id, s.title, s.amountText, s.paidById, s.members.map { it.id }.filter { it in s.participantIds }, s.itemSplits, payers, allowDuplicate)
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
