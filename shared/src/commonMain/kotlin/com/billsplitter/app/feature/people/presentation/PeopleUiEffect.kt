/**
 * PeopleUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.people.presentation

sealed interface PeopleUiEffect {
    sealed interface Navigation : PeopleUiEffect {
        data object NavigateBack : Navigation
        data object ToAssign : Navigation
        data object ToPro : Navigation
    }

    sealed interface Ui : PeopleUiEffect {
        data class ShowMessage(val message: String) : Ui
    }
}
