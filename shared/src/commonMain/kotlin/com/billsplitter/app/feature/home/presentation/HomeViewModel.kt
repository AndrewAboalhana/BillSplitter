package com.billsplitter.app.feature.home.presentation

import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.bill.domain.usecase.EnableManualEntryUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ResetBillUseCase

class HomeViewModel(
    private val resetBill: ResetBillUseCase,
    private val enableManualEntry: EnableManualEntryUseCase,
) : BaseViewModel<HomeIntent, HomeUiState, HomeUiEffect>(HomeUiState()) {

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.NewBillClicked -> { resetBill(); sendEffect(HomeUiEffect.Navigation.ToScan) }
            HomeIntent.ManualEntryClicked -> { resetBill(); enableManualEntry(); sendEffect(HomeUiEffect.Navigation.ToScan) }
            HomeIntent.SettingsClicked -> sendEffect(HomeUiEffect.Navigation.ToSettings)
            HomeIntent.GroupsClicked -> sendEffect(HomeUiEffect.Navigation.ToGroups)
        }
    }
}
