/**
 * ScanQuotaRepositoryImpl
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.data.repository

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.scan.domain.model.ScanQuota
import com.billsplitter.app.feature.scan.domain.repository.ScanQuotaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonPrimitive

class ScanQuotaRepositoryImpl(private val client: SupabaseClient, private val deviceId: com.billsplitter.app.core.platform.DeviceId) : ScanQuotaRepository {
    private val _quota = MutableStateFlow<ScanQuota?>(null)
    override val quota: StateFlow<ScanQuota?> = _quota.asStateFlow()

    override suspend fun refresh(): Result<Unit> = try {
        val row = (client.rpc("get_scan_quota", kotlinx.serialization.json.buildJsonObject { put("p_device", deviceId.value) }) as? JsonArray)?.firstOrNull() as? JsonObject
        val used = row?.get("used")?.jsonPrimitive?.intOrNull
        val limit = row?.get("daily_limit")?.jsonPrimitive?.intOrNull
        if (used != null && limit != null) _quota.value = ScanQuota(used, limit)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun update(quota: ScanQuota) { _quota.value = quota }
    override fun clear() { _quota.value = null }
}
