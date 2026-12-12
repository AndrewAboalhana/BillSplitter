/**
 * ProRepositoryImpl
 *
 * Entitlement cache: StateFlow<ProState> refreshed from the `my_pro` RPC; cleared on sign-out/delete.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.data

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

class ProRepositoryImpl(private val client: SupabaseClient) : ProRepository {
    private val _state = MutableStateFlow(ProState())
    override val state: StateFlow<ProState> = _state.asStateFlow()

    override suspend fun refresh(): Result<Unit> = try {
        val obj = client.rpc("my_entitlement") as? JsonObject
        if (obj != null) {
            _state.value = ProState(
                isPro = obj["pro"]?.jsonPrimitive?.booleanOrNull == true,
                status = obj["status"].str(),
                expiresAt = obj["expires_at"].str(),
            )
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
        Result.failure(e)
    }

    override fun clear() { _state.value = ProState() }

    private fun kotlinx.serialization.json.JsonElement?.str(): String? =
        if (this == null || this is JsonNull) null else jsonPrimitive.contentOrNull
}
