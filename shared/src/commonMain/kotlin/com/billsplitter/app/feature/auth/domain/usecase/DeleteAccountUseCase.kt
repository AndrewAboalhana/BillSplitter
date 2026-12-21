/**
 * DeleteAccountUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.domain.usecase

import com.billsplitter.app.feature.auth.domain.repository.AuthRepository
import com.billsplitter.app.feature.pro.domain.repository.ProRepository

class DeleteAccountUseCase(private val repository: AuthRepository, private val pro: ProRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.deleteAccount().onSuccess { pro.clear() }
}
