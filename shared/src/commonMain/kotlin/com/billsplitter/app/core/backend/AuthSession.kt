/**
 * AuthSession
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.backend

import com.billsplitter.app.core.platform.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val displayName: String,
    /** Anonymous (no email) session used only to scan receipts without an account. */
    val guest: Boolean = false,
)

/**
 * Holds the signed-in session in memory and persists it.
 * NOTE: stored in plain SharedPreferences/NSUserDefaults in this release; Keystore/Keychain is in docs/BACKLOG.md.
 */
/** Session tokens live in [secure] (Keystore / Keychain); an older plain copy in [legacy] is moved over once. */
class SessionStore(private val secure: com.billsplitter.app.core.security.SecureStore, private val legacy: KeyValueStore) {
    private val json = Json { ignoreUnknownKeys = true }
    private val _session = MutableStateFlow(load())
    val session: StateFlow<AuthSession?> = _session.asStateFlow()

    fun save(session: AuthSession) {
        secure.put(KEY, json.encodeToString(AuthSession.serializer(), session))
        _session.value = session
    }

    fun clear() {
        secure.remove(KEY)
        legacy.remove(KEY)
        _session.value = null
    }

    private fun load(): AuthSession? {
        val raw = secure.get(KEY) ?: legacy.getString(KEY)?.also { old ->
            // One-time migration from the plain store.
            runCatching { secure.put(KEY, old); legacy.remove(KEY) }
        }
        return raw?.let { runCatching { json.decodeFromString(AuthSession.serializer(), it) }.getOrNull() }
    }

    private companion object { const val KEY = "auth_session" }
}
