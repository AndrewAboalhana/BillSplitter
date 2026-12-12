/**
 * SignUpUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.domain.usecase

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.feature.auth.domain.model.SignUpOutcome
import com.billsplitter.app.feature.auth.domain.repository.AuthRepository

class SignUpUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(name: String, email: String, password: String): Result<SignUpOutcome> {
        if (name.trim().length !in 1..60) return Result.failure(BackendException("invalid_name"))
        if (!isValidEmail(email)) return Result.failure(BackendException("invalid_email"))
        if (password.length < MIN_PASSWORD) return Result.failure(BackendException("weak_password"))
        return repository.signUp(name.trim(), email.trim(), password)
    }

    companion object { const val MIN_PASSWORD = 8 }
}
