/**
 * GuestSessionUseCases
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.domain.usecase

import com.billsplitter.app.feature.auth.domain.repository.AuthRepository

class HasSessionUseCase(private val repository: AuthRepository) {
    operator fun invoke(): Boolean = repository.hasSession.value
}

class EnsureGuestSessionUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.ensureGuestSession()
}
