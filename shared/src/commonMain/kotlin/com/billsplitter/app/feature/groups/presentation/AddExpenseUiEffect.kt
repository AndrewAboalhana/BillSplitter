/**
 * AddExpenseUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

sealed interface AddExpenseUiEffect {
    sealed interface Navigation : AddExpenseUiEffect {
        data object NavigateBack : Navigation
        data object ToScan : Navigation
    }
}
