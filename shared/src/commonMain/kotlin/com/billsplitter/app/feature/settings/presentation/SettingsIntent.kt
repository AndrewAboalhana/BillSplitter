/**
 * SettingsIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.presentation

import com.billsplitter.app.feature.settings.domain.model.ThemeMode

sealed interface SettingsIntent {
    data object SignInClicked : SettingsIntent
    data object SignOutClicked : SettingsIntent
    data object SignOutConfirmed : SettingsIntent
    data object DeleteAccountClicked : SettingsIntent
    data object DeleteAccountConfirmed : SettingsIntent
    data object DialogDismissed : SettingsIntent
    data object RevokeConsentClicked : SettingsIntent
    data object PrivacyPolicyClicked : SettingsIntent
    data class InstapayChanged(val value: String) : SettingsIntent
    data object InstapaySaveClicked : SettingsIntent
    data class ThemeSelected(val mode: ThemeMode) : SettingsIntent
    data class LanguageSelected(val language: com.billsplitter.app.feature.settings.domain.model.AppLanguage) : SettingsIntent
    /** Pro card: "جرّب Pro" / "إدارة الاشتراك" → Pro screen; "ذكرياتي" → Memories. */
    data object ProClicked : SettingsIntent
    data object MemoriesClicked : SettingsIntent
    data object BackClicked : SettingsIntent
}
