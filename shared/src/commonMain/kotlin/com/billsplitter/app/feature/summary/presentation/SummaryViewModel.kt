package com.billsplitter.app.feature.summary.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ObserveBillUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ResetBillUseCase
import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.history.domain.usecase.SaveBillToHistoryUseCase
import kotlinx.coroutines.launch

class SummaryViewModel(
    private val observeBill: ObserveBillUseCase,
    private val calculateShares: CalculateSharesUseCase,
    private val resetBill: ResetBillUseCase,
    private val saveToHistory: SaveBillToHistoryUseCase,
    private val receiptSource: com.billsplitter.app.feature.receipt.domain.ReceiptSource,
) : BaseViewModel<SummaryIntent, SummaryUiState, SummaryUiEffect>(SummaryUiState()) {

    private var latestBill = Bill()

    init {
        viewModelScope.launch {
            observeBill().collect { bill ->
                latestBill = bill
                setState {
                    copy(
                        shares = calculateShares(bill),
                        totals = calculateShares.totals(bill),
                        serviceRate = bill.effectiveServiceRate,
                        vatRate = bill.effectiveVatRate,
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
                saveToHistory(latestBill)
                resetBill()
                setState { copy(expandedIds = emptySet()) }
                sendEffect(SummaryUiEffect.Navigation.ToNewBill)
            }
            SummaryIntent.ShareReceiptClicked -> {
                receiptSource.override.value = null
                receiptSource.caption.value = ""
                sendEffect(SummaryUiEffect.Navigation.ToReceiptStudio)
            }
            SummaryIntent.BackClicked -> sendEffect(SummaryUiEffect.Navigation.NavigateBack)
        }
    }
}
