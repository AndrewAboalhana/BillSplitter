/**
 * SignOutUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.domain.usecase

import com.billsplitter.app.feature.auth.domain.repository.AuthRepository

class SignOutUseCase(private val repository: AuthRepository) {
    operator fun invoke() = repository.signOut()
}
