package com.billsplitter.app.feature.settings.presentation

sealed interface SettingsUiEffect {
    sealed interface Navigation : SettingsUiEffect {
        data object NavigateBack : Navigation
    }

    sealed interface Ui : SettingsUiEffect {
        data class ShowMessage(val message: String) : Ui
    }
}
