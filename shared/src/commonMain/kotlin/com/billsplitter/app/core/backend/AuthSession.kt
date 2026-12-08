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
class SessionStore(private val store: KeyValueStore) {
    private val json = Json { ignoreUnknownKeys = true }
    private val _session = MutableStateFlow(load())
    val session: StateFlow<AuthSession?> = _session.asStateFlow()

    fun save(session: AuthSession) {
        store.putString(KEY, json.encodeToString(AuthSession.serializer(), session))
        _session.value = session
    }

    fun clear() {
        store.remove(KEY)
        _session.value = null
    }

    private fun load(): AuthSession? =
        store.getString(KEY)?.let { runCatching { json.decodeFromString(AuthSession.serializer(), it) }.getOrNull() }

    private companion object { const val KEY = "auth_session" }
}
