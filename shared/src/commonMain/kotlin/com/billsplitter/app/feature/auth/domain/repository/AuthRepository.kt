/**
 * AuthRepository
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.domain.repository

import com.billsplitter.app.feature.auth.domain.model.AuthUser
import com.billsplitter.app.feature.auth.domain.model.SignUpOutcome
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    /** null = signed out. */
    val user: StateFlow<AuthUser?>
    /** true for any session, including an anonymous guest one ([user] stays null for guests). */
    val hasSession: StateFlow<Boolean>
    suspend fun ensureGuestSession(): Result<Unit>
    suspend fun signIn(email: String, password: String): Result<Unit>
    /** Google / Apple: ID token from the native sheet → Supabase session. */
    suspend fun signInWithIdToken(provider: String, idToken: String, nonce: String?, name: String?): Result<Unit>
    suspend fun signUp(name: String, email: String, password: String): Result<SignUpOutcome>
    fun signOut()
    suspend fun deleteAccount(): Result<Unit>
}
