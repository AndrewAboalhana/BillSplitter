/**
 * ObserveAuthUserUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.domain.usecase

import com.billsplitter.app.feature.auth.domain.model.AuthUser
import com.billsplitter.app.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveAuthUserUseCase(private val repository: AuthRepository) {
    operator fun invoke(): StateFlow<AuthUser?> = repository.user
}
