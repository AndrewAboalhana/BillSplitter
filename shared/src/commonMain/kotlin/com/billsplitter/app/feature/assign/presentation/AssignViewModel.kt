/**
 * AssignViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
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
    private val calculateShares: com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase,
) : BaseViewModel<AssignIntent, AssignUiState, AssignUiEffect>(AssignUiState()) {

    init {
        viewModelScope.launch {
            observeBill().collect { bill ->
                setState {
                    val stillThere = bill.people.any { it.id == activePersonId }
                    copy(
                        bill = bill, activePersonId = if (stillThere) activePersonId else bill.people.firstOrNull()?.id,
                        shares = calculateShares(bill).associate { it.person.id to it.total },
                    )
                }
            }
        }
    }

    override fun onIntent(intent: AssignIntent) {
        when (intent) {
            is AssignIntent.PersonSelected -> setState { copy(activePersonId = intent.personId) }
            is AssignIntent.ItemClicked -> uiState.value.activePersonId?.let { toggleAssignment(intent.itemId, it) }
            AssignIntent.SplitAllClicked -> assignAll()
            is AssignIntent.ItemPersonToggled -> toggleAssignment(intent.itemId, intent.personId)
            AssignIntent.NextClicked -> sendEffect(AssignUiEffect.Navigation.ToSummary)
            AssignIntent.BackClicked -> sendEffect(AssignUiEffect.Navigation.NavigateBack)
        }
    }
}
