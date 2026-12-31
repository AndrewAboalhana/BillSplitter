/**
 * SettingsUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.presentation

sealed interface SettingsUiEffect {
    sealed interface Navigation : SettingsUiEffect {
        data object NavigateBack : Navigation
        data object ToAuth : Navigation
        data object ToPro : Navigation
        data object ToMemories : Navigation
        data object ToHome : Navigation
        data object ToProfile : Navigation
    }

    sealed interface Ui : SettingsUiEffect {
        data class ShowMessage(val message: String) : Ui
        data class OpenUrl(val url: String) : Ui
    }
}
