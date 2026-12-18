/**
 * SignInUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.domain.usecase

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.feature.auth.domain.repository.AuthRepository

class SignInUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): Result<Unit> {
        if (!isValidEmail(email)) return Result.failure(BackendException("invalid_email"))
        if (password.isEmpty()) return Result.failure(BackendException("invalid_credentials"))
        return repository.signIn(email.trim(), password)
    }
}

internal fun isValidEmail(email: String): Boolean {
    val e = email.trim()
    val at = e.indexOf('@')
    return at > 0 && at == e.lastIndexOf('@') && e.substring(at + 1).let { it.contains('.') && !it.startsWith('.') && !it.endsWith('.') } && ' ' !in e
}
