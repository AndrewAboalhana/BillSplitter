package com.billsplitter.app.feature.settings.presentation

import com.billsplitter.app.feature.settings.domain.model.AiProvider

sealed interface SettingsIntent {
    data class ProviderChanged(val provider: AiProvider) : SettingsIntent
    data class GeminiKeyChanged(val value: String) : SettingsIntent
    data class OpenAiKeyChanged(val value: String) : SettingsIntent
    data class GeminiModelChanged(val value: String) : SettingsIntent
    data class OpenAiModelChanged(val value: String) : SettingsIntent
    data object SaveClicked : SettingsIntent
    data object BackClicked : SettingsIntent
}
