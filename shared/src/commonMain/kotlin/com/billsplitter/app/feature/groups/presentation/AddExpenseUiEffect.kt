package com.billsplitter.app.feature.groups.presentation

sealed interface AddExpenseUiEffect {
    sealed interface Navigation : AddExpenseUiEffect {
        data object NavigateBack : Navigation
    }
}
