package com.billsplitter.app.feature.auth.domain.repository

import com.billsplitter.app.feature.auth.domain.model.AuthUser
import com.billsplitter.app.feature.auth.domain.model.SignUpOutcome
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    /** null = signed out. */
    val user: StateFlow<AuthUser?>
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signUp(name: String, email: String, password: String): Result<SignUpOutcome>
    fun signOut()
    suspend fun deleteAccount(): Result<Unit>
}
