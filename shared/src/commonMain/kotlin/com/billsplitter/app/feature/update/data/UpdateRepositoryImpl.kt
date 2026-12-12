/**
 * UpdateRepositoryImpl — public REST read of app_config (works before sign-in, anon key only).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.update.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.update.domain.model.AppConfig
import com.billsplitter.app.feature.update.domain.repository.UpdateRepository
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

class UpdateRepositoryImpl(private val client: SupabaseClient) : UpdateRepository {
    override suspend fun config(platform: String): Result<AppConfig?> = runCatching {
        val rows = client.publicGet("app_config?platform=eq.$platform&select=min_version,latest_version,store_url,message_ar,message_en") as? JsonArray
        val o = rows?.firstOrNull() as? JsonObject ?: return@runCatching null
        fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull.orEmpty()
        fun i(k: String) = o[k]?.jsonPrimitive?.intOrNull ?: 1
        AppConfig(i("min_version"), i("latest_version"), s("store_url"), s("message_ar"), s("message_en"))
    }
}
