/**
 * HomeViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.home.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.history.domain.usecase.ObserveHistoryUseCase
import kotlinx.coroutines.launch
import com.billsplitter.app.feature.bill.domain.usecase.EnableManualEntryUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ResetBillUseCase

class HomeViewModel(
    private val resetBill: ResetBillUseCase,
    private val enableManualEntry: EnableManualEntryUseCase,
    private val observeHistory: ObserveHistoryUseCase,
) : BaseViewModel<HomeIntent, HomeUiState, HomeUiEffect>(HomeUiState()) {

    init {
        viewModelScope.launch { observeHistory().collect { list -> setState { copy(recent = list.take(3)) } } }
    }

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.NewBillClicked -> { resetBill(); sendEffect(HomeUiEffect.Navigation.ToScan) }
            HomeIntent.ManualEntryClicked -> { resetBill(); enableManualEntry(); sendEffect(HomeUiEffect.Navigation.ToScan) }
            HomeIntent.SettingsClicked -> sendEffect(HomeUiEffect.Navigation.ToSettings)
            HomeIntent.GroupsClicked -> sendEffect(HomeUiEffect.Navigation.ToGroups)
        }
    }
}
