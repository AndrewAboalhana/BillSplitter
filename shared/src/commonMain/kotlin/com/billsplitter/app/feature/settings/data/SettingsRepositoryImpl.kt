package com.billsplitter.app.feature.settings.data

import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.feature.settings.domain.model.AiProvider
import com.billsplitter.app.feature.settings.domain.model.AppSettings
import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// NOTE: keys live in plain SharedPreferences/NSUserDefaults in v1. Moving them to Keystore/Keychain is in docs/BACKLOG.md.
class SettingsRepositoryImpl(private val store: KeyValueStore) : SettingsRepository {

    private val _settings = MutableStateFlow(load())
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    override fun save(settings: AppSettings) {
        store.putString(K_PROVIDER, settings.provider.name)
        store.putString(K_GEMINI_KEY, settings.geminiKey)
        store.putString(K_OPENAI_KEY, settings.openAiKey)
        store.putString(K_GEMINI_MODEL, settings.geminiModel)
        store.putString(K_OPENAI_MODEL, settings.openAiModel)
        store.putString(K_CONSENT, settings.aiConsentGiven.toString())
        _settings.value = settings
    }

    private fun load(): AppSettings = AppSettings(
        provider = store.getString(K_PROVIDER)?.let { runCatching { AiProvider.valueOf(it) }.getOrNull() } ?: AiProvider.Gemini,
        geminiKey = store.getString(K_GEMINI_KEY).orEmpty(),
        openAiKey = store.getString(K_OPENAI_KEY).orEmpty(),
        geminiModel = store.getString(K_GEMINI_MODEL)?.takeIf { it.isNotBlank() } ?: AppSettings.DEFAULT_GEMINI_MODEL,
        openAiModel = store.getString(K_OPENAI_MODEL)?.takeIf { it.isNotBlank() } ?: AppSettings.DEFAULT_OPENAI_MODEL,
        aiConsentGiven = store.getString(K_CONSENT) == "true",
    )

    private companion object {
        const val K_PROVIDER = "provider"
        const val K_GEMINI_KEY = "gemini_key"
        const val K_OPENAI_KEY = "openai_key"
        const val K_GEMINI_MODEL = "gemini_model"
        const val K_OPENAI_MODEL = "openai_model"
        const val K_CONSENT = "ai_consent"
    }
}
