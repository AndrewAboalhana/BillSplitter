/**
 * AssignUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.assign.presentation

sealed interface AssignUiEffect {
    sealed interface Navigation : AssignUiEffect {
        data object NavigateBack : Navigation
        data object ToSummary : Navigation
    }

    sealed interface Ui : AssignUiEffect {
        data class ShowMessage(val message: String) : Ui
    }
}
