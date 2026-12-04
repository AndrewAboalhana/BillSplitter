package com.billsplitter.app.feature.settings.presentation

import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.billsplitter.app.feature.settings.domain.usecase.SaveSettingsUseCase

class SettingsViewModel(
    observeSettings: ObserveSettingsUseCase,
    private val saveSettings: SaveSettingsUseCase,
) : BaseViewModel<SettingsIntent, SettingsUiState, SettingsUiEffect>(SettingsUiState(form = observeSettings().value)) {

    override fun onIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.ProviderChanged -> setState { copy(form = form.copy(provider = intent.provider)) }
            is SettingsIntent.GeminiKeyChanged -> setState { copy(form = form.copy(geminiKey = intent.value)) }
            is SettingsIntent.OpenAiKeyChanged -> setState { copy(form = form.copy(openAiKey = intent.value)) }
            is SettingsIntent.GeminiModelChanged -> setState { copy(form = form.copy(geminiModel = intent.value)) }
            is SettingsIntent.OpenAiModelChanged -> setState { copy(form = form.copy(openAiModel = intent.value)) }
            SettingsIntent.SaveClicked -> {
                saveSettings(uiState.value.form)
                sendEffect(SettingsUiEffect.Ui.ShowMessage("✅ تم الحفظ"))
                sendEffect(SettingsUiEffect.Navigation.NavigateBack)
            }
            SettingsIntent.BackClicked -> sendEffect(SettingsUiEffect.Navigation.NavigateBack)
        }
    }
}
