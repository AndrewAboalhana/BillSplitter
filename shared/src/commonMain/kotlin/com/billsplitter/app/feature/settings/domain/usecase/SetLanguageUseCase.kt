/**
 * SetLanguageUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.domain.usecase

import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository

class SetLanguageUseCase(private val repository: SettingsRepository) {
    operator fun invoke(language: AppLanguage) = repository.save(repository.settings.value.copy(language = language))
}
