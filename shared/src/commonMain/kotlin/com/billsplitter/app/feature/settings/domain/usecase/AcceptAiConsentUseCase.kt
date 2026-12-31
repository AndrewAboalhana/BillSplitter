/**
 * AcceptAiConsentUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.domain.usecase

import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository

class AcceptAiConsentUseCase(private val repository: SettingsRepository) {
    operator fun invoke() = repository.save(repository.settings.value.copy(aiConsentGiven = true))
    /** Shopping-list words only. */
    fun forText() = repository.save(repository.settings.value.copy(aiTextConsentGiven = true))
}
