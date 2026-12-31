/**
 * AppSettings
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.domain.model

enum class ThemeMode { System, Light, Dark }

enum class AppLanguage { Ar, En }

data class AppSettings(
    /** Apple 5.1.2(i) / Play: explicit consent before sending receipt photos to a third-party AI. */
    val aiConsentGiven: Boolean = false,
    /** The same for unknown words of the shopping list (text, not photos). */
    val aiTextConsentGiven: Boolean = false,
    val theme: ThemeMode = ThemeMode.System,
    val language: AppLanguage = AppLanguage.Ar,
)
