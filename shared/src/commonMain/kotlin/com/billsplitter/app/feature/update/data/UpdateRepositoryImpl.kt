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
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive

class UpdateRepositoryImpl(private val client: SupabaseClient) : UpdateRepository {
    private val _current = kotlinx.coroutines.flow.MutableStateFlow<AppConfig?>(null)
    override val current: kotlinx.coroutines.flow.StateFlow<AppConfig?> = _current

    override suspend fun config(platform: String): Result<AppConfig?> = runCatching {
        val rows = client.publicGet("app_config?platform=eq.$platform&select=*") as? JsonArray
        val o = rows?.firstOrNull() as? JsonObject ?: return@runCatching null
        fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull.orEmpty()
        fun i(k: String) = o[k]?.jsonPrimitive?.intOrNull ?: 1
        val flags = (o["flags"] as? JsonObject)?.mapNotNull { (k, v) -> (v as? kotlinx.serialization.json.JsonPrimitive)?.booleanOrNull?.let { k to it } }?.toMap().orEmpty()
        AppConfig(
            i("min_version"), i("latest_version"), s("store_url"), s("message_ar"), s("message_en"),
            flags = flags, bannerAr = s("banner_ar"), bannerEn = s("banner_en"), bannerWarning = s("banner_kind") == "warning",
            supportEmail = s("support_email"),
            bannerUntilMs = s("banner_until").takeIf { it.length >= 16 }?.let { isoToMs(it) } ?: 0L,
            maintenance = o["maintenance"]?.jsonPrimitive?.booleanOrNull == true,
            maintenanceAr = s("maintenance_ar"), maintenanceEn = s("maintenance_en"),
            rollouts = (o["rollouts"] as? JsonObject)?.mapNotNull { (k, v) ->
                val r = v as? JsonObject ?: return@mapNotNull null
                k to com.billsplitter.app.feature.update.domain.model.FlagRollout(
                    percent = r["pct"]?.jsonPrimitive?.intOrNull?.coerceIn(0, 100) ?: 100,
                    users = (r["users"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }?.toSet().orEmpty(),
                    minVersion = r["min_version"]?.jsonPrimitive?.intOrNull ?: 0,
                )
            }?.toMap().orEmpty(),
            labels = (o["labels"] as? JsonObject)?.mapNotNull { (k, v) ->
                val l = v as? JsonObject ?: return@mapNotNull null
                val kind = com.billsplitter.app.feature.update.domain.model.FeatureLabelKind.entries.firstOrNull { it.key == l["kind"]?.jsonPrimitive?.contentOrNull } ?: return@mapNotNull null
                k to com.billsplitter.app.feature.update.domain.model.FeatureLabel(kind, l["until"]?.jsonPrimitive?.contentOrNull)
            }?.toMap().orEmpty(),
            values = (o["config_values"] as? JsonObject)?.mapNotNull { (k, v) -> (v as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull?.let { k to it } }?.toMap().orEmpty(),
        )
    }.onSuccess { _current.value = it }

    /** UTC "2026-12-20T10:00:00+00:00" → epoch ms (KMP-pure, minutes precision). */
    private fun isoToMs(iso: String): Long = runCatching {
        val y = iso.substring(0, 4).toLong(); val m = iso.substring(5, 7).toLong(); val d = iso.substring(8, 10).toLong()
        val hh = iso.substring(11, 13).toLong(); val mm = iso.substring(14, 16).toLong()
        val yy = if (m <= 2) y - 1 else y
        val era = (if (yy >= 0) yy else yy - 399) / 400
        val yoe = yy - era * 400
        val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        ((era * 146097 + doe - 719468) * 86400 + hh * 3600 + mm * 60) * 1000
    }.getOrDefault(0L)
}
