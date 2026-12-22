/**
 * ProRepositoryImpl
 *
 * Entitlement cache: StateFlow<ProState> refreshed from the `my_pro` RPC; cleared on sign-out/delete.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.data

import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.pro.domain.model.ProState
import com.billsplitter.app.feature.pro.domain.repository.ProRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class ProRepositoryImpl(
    private val client: SupabaseClient,
    private val auth: com.billsplitter.app.feature.auth.domain.repository.AuthRepository,
    private val store: com.billsplitter.app.core.platform.KeyValueStore,
) : ProRepository {
    private val _state = MutableStateFlow(ProState())
    override val state: StateFlow<ProState> = _state.asStateFlow()
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)
    private var userId: String? = null

    init {
        // Entitlement follows the signed-in account: show the last known answer at once (cache), then ask the
        // server (a few retries — the app often starts offline/slow). Sign-out clears it.
        scope.launch {
            auth.user.map { it?.id }.distinctUntilChanged().collect { id ->
                userId = id
                if (id == null) { _state.value = ProState(); return@collect }
                _state.value = readCache(id)
                for (attempt in 0 until 3) {
                    if (refresh().isSuccess) break
                    kotlinx.coroutines.delay(2_000L * (attempt + 1))
                }
            }
        }
    }

    private fun cacheKey(id: String) = "pro_state_$id"
    private fun readCache(id: String): ProState {
        val raw = store.getString(cacheKey(id)) ?: return ProState()
        val parts = raw.split('|')
        return ProState(isPro = parts.getOrNull(0) == "1", status = parts.getOrNull(1)?.ifBlank { null }, expiresAt = parts.getOrNull(2)?.ifBlank { null }, known = false)
    }
    private fun writeCache(id: String, s: ProState) =
        store.putString(cacheKey(id), listOf(if (s.isPro) "1" else "0", s.status.orEmpty(), s.expiresAt.orEmpty()).joinToString("|"))

    override suspend fun refresh(): Result<Unit> = try {
        val obj = client.rpc("my_entitlement") as? JsonObject
        if (obj != null) {
            val fresh = ProState(
                isPro = obj["pro"]?.jsonPrimitive?.booleanOrNull == true,
                status = obj["status"].str(),
                expiresAt = obj["expires_at"].str(),
                known = true,
            )
            _state.value = fresh
            userId?.let { writeCache(it, fresh) }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun verify(purchaseToken: String): Result<Boolean> = try {
        val r = client.callFunction("verify-purchase", buildJsonObject { put("purchase_token", purchaseToken) })
        val pro = r["pro"]?.jsonPrimitive?.booleanOrNull == true
        if (pro) refresh()
        Result.success(pro)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Keep the server's short reason (e.g. "upstream_error: apple_401") so support can tell what failed.
        val be = e as? com.billsplitter.app.core.backend.BackendException
        val detail = be?.body?.get("detail")?.jsonPrimitive?.contentOrNull
        Result.failure(Exception(listOfNotNull(be?.code ?: e.message, detail).joinToString(": ")))
    }

    override fun clear() {
        userId?.let { store.remove(cacheKey(it)) }
        _state.value = ProState()
    }

    private fun kotlinx.serialization.json.JsonElement?.str(): String? =
        if (this == null || this is JsonNull) null else jsonPrimitive.contentOrNull
}
