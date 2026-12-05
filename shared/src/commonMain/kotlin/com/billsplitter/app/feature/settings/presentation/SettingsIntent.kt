package com.billsplitter.app.feature.settings.presentation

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
    data object BackClicked : SettingsIntent
}
