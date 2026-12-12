/**
 * ProUiEffect
 *
 * One-off Pro screen events: navigation (back, auth) and UI (snackbar, open store URL).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.presentation

sealed interface ProUiEffect {
    sealed interface Navigation : ProUiEffect {
        data object NavigateBack : Navigation
        data object ToAuth : Navigation
    }

    sealed interface Ui : ProUiEffect {
        data class ShowMessage(val message: String) : Ui
        data class OpenUrl(val url: String) : Ui
    }
}
