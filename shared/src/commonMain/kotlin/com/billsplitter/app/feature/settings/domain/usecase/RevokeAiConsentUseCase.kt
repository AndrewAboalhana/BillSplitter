/**
 * RevokeAiConsentUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.domain.usecase

import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository

/** Lets the user take back AI consent: the next scan asks again. */
class RevokeAiConsentUseCase(private val repository: SettingsRepository) {
    operator fun invoke() = repository.save(repository.settings.value.copy(aiConsentGiven = false, aiTextConsentGiven = false))
}
