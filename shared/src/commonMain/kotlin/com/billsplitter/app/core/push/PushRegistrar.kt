/**
 * PushRegistrar — keeps the backend's `device_tokens` row for this device in sync.
 *
 * - [start]: whenever a user signs in, fetches the token from [PushTokenSource] and registers it
 *   (`register_push_token` RPC). Signed out / no token → nothing.
 * - [onNewToken]: FCM rotated the token (called from the Android messaging service).
 * Failures are ignored: push is best-effort, the in-app feed still works.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.push

import com.billsplitter.app.core.backend.SessionStore
import com.billsplitter.app.core.backend.SupabaseClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class PushRegistrar(
    private val source: PushTokenSource,
    private val client: SupabaseClient,
    private val sessions: SessionStore,
    private val scope: CoroutineScope,
) {
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            sessions.session.map { it?.accessToken != null }.distinctUntilChanged().collect { signedIn ->
                if (signedIn) source.token()?.let { register(it) }
            }
        }
    }

    fun onNewToken(token: String) {
        scope.launch { if (sessions.session.value != null) register(token) }
    }

    private suspend fun register(token: String) {
        runCatching {
            client.rpc("register_push_token", buildJsonObject { put("p_token", token); put("p_platform", source.platform) })
        }
    }
}
