/**
 * SetThemeUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.domain.usecase

import com.billsplitter.app.feature.settings.domain.model.ThemeMode
import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository

class SetThemeUseCase(private val repository: SettingsRepository) {
    operator fun invoke(mode: ThemeMode) = repository.save(repository.settings.value.copy(theme = mode))
}
