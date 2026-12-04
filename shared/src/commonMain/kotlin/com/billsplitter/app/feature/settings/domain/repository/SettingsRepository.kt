package com.billsplitter.app.feature.settings.domain.repository

import com.billsplitter.app.feature.settings.domain.model.AppSettings
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    val settings: StateFlow<AppSettings>
    fun save(settings: AppSettings)
}
