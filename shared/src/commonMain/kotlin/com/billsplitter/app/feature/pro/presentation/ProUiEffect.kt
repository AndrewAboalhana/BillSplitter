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
