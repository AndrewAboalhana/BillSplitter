package com.billsplitter.app.feature.groups.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.groups.domain.usecase.AddExpenseUseCase
import com.billsplitter.app.feature.groups.domain.usecase.GetGroupDetailUseCase
import com.billsplitter.app.feature.groups.domain.usecase.ObserveActiveGroupIdUseCase
import kotlinx.coroutines.launch

class AddExpenseViewModel(
    private val observeActiveGroup: ObserveActiveGroupIdUseCase,
    private val getGroup: GetGroupDetailUseCase,
    private val addExpense: AddExpenseUseCase,
) : BaseViewModel<AddExpenseIntent, AddExpenseUiState, AddExpenseUiEffect>(AddExpenseUiState()) {

    override fun onIntent(intent: AddExpenseIntent) {
        when (intent) {
            AddExpenseIntent.Started, AddExpenseIntent.RetryClicked -> load()
            is AddExpenseIntent.TitleChanged -> setState { copy(title = intent.value, formError = null) }
            is AddExpenseIntent.AmountChanged -> setState { copy(amountText = intent.value, formError = null) }
            is AddExpenseIntent.PayerSelected -> setState { copy(paidById = intent.memberId, formError = null) }
            is AddExpenseIntent.ParticipantToggled -> setState {
                copy(participantIds = if (intent.memberId in participantIds) participantIds - intent.memberId else participantIds + intent.memberId, formError = null)
            }
            AddExpenseIntent.SelectAllClicked -> setState { copy(participantIds = members.map { it.id }.toSet(), formError = null) }
            AddExpenseIntent.SaveClicked -> save()
            AddExpenseIntent.BackClicked -> sendEffect(AddExpenseUiEffect.Navigation.NavigateBack)
        }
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

    private fun save() {
        val s = uiState.value
        val id = observeActiveGroup().value ?: return
        if (s.isSaving) return
        viewModelScope.launch {
            setState { copy(isSaving = true, formError = null) }
            addExpense(id, s.title, s.amountText, s.paidById, s.members.map { it.id }.filter { it in s.participantIds })
                .onSuccess {
                    setState { copy(isSaving = false) }
                    sendEffect(AddExpenseUiEffect.Navigation.NavigateBack)
                }
                .onFailure { e -> setState { copy(isSaving = false, formError = e.toUserMessage()) } }
        }
    }
}
