package com.billsplitter.app.feature.settings.domain.usecase

import com.billsplitter.app.feature.settings.domain.model.AppSettings
import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository

class SaveSettingsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(settings: AppSettings) = repository.save(
        settings.copy(
            geminiKey = settings.geminiKey.trim(),
            openAiKey = settings.openAiKey.trim(),
            geminiModel = settings.geminiModel.trim().ifEmpty { AppSettings.DEFAULT_GEMINI_MODEL },
            openAiModel = settings.openAiModel.trim().ifEmpty { AppSettings.DEFAULT_OPENAI_MODEL },
        )
    )
}
