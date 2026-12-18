/**
 * SessionRepositoryImpl
 *
 * Calls the `touch_session` RPC (the server writes at most once per 10 minutes). Failures are ignored:
 * stats must never break the app.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.session.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.session.domain.repository.SessionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SessionRepositoryImpl(private val client: SupabaseClient) : SessionRepository {
    override suspend fun touch(platform: String, versionCode: Int) {
        try {
            client.rpc("touch_session", buildJsonObject { put("p_platform", platform); put("p_version", versionCode) })
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
        }
    }
}
