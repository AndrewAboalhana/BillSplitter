/**
 * ObserveSettingsUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.domain.usecase

import com.billsplitter.app.feature.settings.domain.model.AppSettings
import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveSettingsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(): StateFlow<AppSettings> = repository.settings
}
