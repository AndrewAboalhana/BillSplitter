/**
 * AuthRepositoryImpl
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.data

import com.billsplitter.app.core.backend.AuthSession
import com.billsplitter.app.core.backend.SessionStore
import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.auth.domain.model.AuthUser
import com.billsplitter.app.feature.auth.domain.model.SignUpOutcome
import com.billsplitter.app.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.JsonObject

class AuthRepositoryImpl(
    private val client: SupabaseClient,
    private val sessions: SessionStore,
    private val appleCode: com.billsplitter.app.core.auth.AppleAuthCode,
) : AuthRepository {

    // Derived from the session store, so a sign-out caused by a failed token refresh also flips the UI.
    // Singleton for the app's lifetime, so an app-scoped coroutine scope is fine here.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    override val user: StateFlow<AuthUser?> = sessions.session
        .map { it?.takeUnless { s -> s.guest }?.toUser() }
        .stateIn(scope, SharingStarted.Eagerly, sessions.session.value?.takeUnless { it.guest }?.toUser())

    override val hasSession: StateFlow<Boolean> = sessions.session
        .map { it != null }
        .stateIn(scope, SharingStarted.Eagerly, sessions.session.value != null)

    override suspend fun ensureGuestSession(): Result<Unit> = call {
        if (sessions.session.value == null) sessions.save(client.signInAnonymously())
    }

    override suspend fun signIn(email: String, password: String): Result<Unit> = call {
        val s = client.signIn(email, password)
        sessions.save(s)
    }

    override suspend fun signInWithIdToken(provider: String, idToken: String, nonce: String?, name: String?): Result<Unit> = call {
        sessions.save(client.signInWithIdToken(provider, idToken, nonce, name))
    }

    override suspend fun signUp(name: String, email: String, password: String): Result<SignUpOutcome> = call {
        val s = client.signUp(email, password, name)
        if (s == null) SignUpOutcome.ConfirmEmail else {
            sessions.save(s)
            SignUpOutcome.SignedIn
        }
    }

    override fun signOut() {
        sessions.clear()
    }

    override suspend fun deleteAccount(): Result<Unit> = call {
        try {
            client.callFunction("delete-account", body("apple_mode", if (appleCode.available) "ask" else "none"))
        } catch (e: com.billsplitter.app.core.backend.BackendException) {
            // The account uses Sign in with Apple: the server needs a fresh code to revoke Apple's tokens first.
            if (e.code != "apple_code_required") throw e
            val code = try {
                appleCode.request()
            } catch (c: CancellationException) {
                throw c
            } catch (c: com.billsplitter.app.core.auth.SocialCancelled) {
                throw c // changed their mind: nothing was deleted
            } catch (_: Exception) {
                null // Apple's sheet is broken: that must not trap someone in an account
            }
            client.callFunction("delete-account", if (code != null) body("apple_code", code) else body("apple_mode", "skip"))
        }
        sessions.clear()
    }

    private fun body(key: String, value: String) = JsonObject(mapOf(key to kotlinx.serialization.json.JsonPrimitive(value)))

    private inline fun <T> call(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun AuthSession.toUser() = AuthUser(userId, email, displayName)
