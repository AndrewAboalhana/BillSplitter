package com.billsplitter.app.feature.summary.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ObserveBillUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ResetBillUseCase
import kotlinx.coroutines.launch

class SummaryViewModel(
    private val observeBill: ObserveBillUseCase,
    private val calculateShares: CalculateSharesUseCase,
    private val resetBill: ResetBillUseCase,
) : BaseViewModel<SummaryIntent, SummaryUiState, SummaryUiEffect>(SummaryUiState()) {

    init {
        viewModelScope.launch {
            observeBill().collect { bill ->
                setState {
                    copy(
                        shares = calculateShares(bill),
                        totals = calculateShares.totals(bill),
                        serviceRate = bill.serviceRate,
                        vatRate = bill.vatRate,
                        currency = bill.currency,
                        unassignedCount = bill.unassigned.size,
                    )
                }
            }
        }
    }

    override fun onIntent(intent: SummaryIntent) {
        when (intent) {
            is SummaryIntent.ToggleExpanded -> setState {
                copy(expandedIds = if (intent.personId in expandedIds) expandedIds - intent.personId else expandedIds + intent.personId)
            }
            SummaryIntent.NewBillClicked -> {
                resetBill()
                setState { copy(expandedIds = emptySet()) }
                sendEffect(SummaryUiEffect.Navigation.ToNewBill)
            }
            SummaryIntent.BackClicked -> sendEffect(SummaryUiEffect.Navigation.NavigateBack)
        }
    }
}
