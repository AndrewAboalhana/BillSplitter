package com.billsplitter.app.feature.assign.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.bill.domain.usecase.AssignAllToEveryoneUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ObserveBillUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ToggleAssignmentUseCase
import kotlinx.coroutines.launch

class AssignViewModel(
    private val observeBill: ObserveBillUseCase,
    private val toggleAssignment: ToggleAssignmentUseCase,
    private val assignAll: AssignAllToEveryoneUseCase,
) : BaseViewModel<AssignIntent, AssignUiState, AssignUiEffect>(AssignUiState()) {

    init {
        viewModelScope.launch { observeBill().collect { bill -> setState { copy(bill = bill) } } }
    }

    override fun onIntent(intent: AssignIntent) {
        when (intent) {
            is AssignIntent.PersonToggled -> toggleAssignment(intent.itemId, intent.personId)
            AssignIntent.SplitAllClicked -> assignAll()
            AssignIntent.NextClicked -> sendEffect(AssignUiEffect.Navigation.ToSummary)
            AssignIntent.BackClicked -> sendEffect(AssignUiEffect.Navigation.NavigateBack)
        }
    }
}
