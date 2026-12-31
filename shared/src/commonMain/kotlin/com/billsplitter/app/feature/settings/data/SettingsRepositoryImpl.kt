/**
 * SettingsRepositoryImpl
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.data

import androidx.compose.ui.text.intl.Locale
import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.core.i18n.firstLanguageFor
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import com.billsplitter.app.feature.settings.domain.model.AppSettings
import com.billsplitter.app.feature.settings.domain.model.ThemeMode
import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepositoryImpl(private val store: KeyValueStore) : SettingsRepository {

    init {
        // v1 let users paste their own AI keys. The backend owns the key now: wipe whatever an older install kept.
        LEGACY_KEYS.forEach(store::remove)
    }

    private val _settings = MutableStateFlow(AppSettings(
        aiConsentGiven = store.getString(K_CONSENT) == "true",
        aiTextConsentGiven = store.getString(K_TEXT_CONSENT) == "true",
        theme = ThemeMode.entries.firstOrNull { it.name == store.getString(K_THEME) } ?: ThemeMode.System,
        language = AppLanguage.entries.firstOrNull { it.name == store.getString(K_LANG) } ?: firstLanguage(),
    ).also { I18n.lang = it.language })
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    override fun save(settings: AppSettings) {
        store.putString(K_CONSENT, settings.aiConsentGiven.toString())
        store.putString(K_TEXT_CONSENT, settings.aiTextConsentGiven.toString())
        store.putString(K_THEME, settings.theme.name)
        store.putString(K_LANG, settings.language.name)
        I18n.lang = settings.language
        _settings.value = settings
    }

    /** Nothing picked yet. An install from before this rule keeps Arabic, so an update never switches someone's language. */
    private fun firstLanguage(): AppLanguage =
        if (store.getString(K_ONBOARDED) != null) AppLanguage.Ar
        else Locale.current.let { firstLanguageFor(it.language, it.region) }

    private companion object {
        const val K_ONBOARDED = "onboarding_seen" // written by OnboardingRepositoryImpl
        const val K_CONSENT = "ai_consent"
        const val K_TEXT_CONSENT = "ai_text_consent"
        const val K_THEME = "theme_mode"
        const val K_LANG = "app_language"
        val LEGACY_KEYS = listOf("provider", "gemini_key", "openai_key", "gemini_model", "openai_model")
    }
}
