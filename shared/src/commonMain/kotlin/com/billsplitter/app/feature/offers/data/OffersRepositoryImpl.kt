/**
 * OffersRepositoryImpl — reads `public.offers` through PostgREST (RLS returns only active, not-ended rows).
 * Picks the Arabic or English title/subtitle by the current app language. Dates are parsed from ISO timestamps.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.offers.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.offers.domain.model.Offer
import com.billsplitter.app.feature.offers.domain.repository.OffersRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

class OffersRepositoryImpl(
    private val client: SupabaseClient,
    private val app: com.billsplitter.app.core.app.AppInfo = com.billsplitter.app.core.app.AppInfo(),
) : OffersRepository {
    override suspend fun upcomingOffers(): Result<List<Offer>> = try {
        // list_offers applies the targeting (audience, platform, language, app version, specific accounts).
        val version = if (app.versionCode == Int.MAX_VALUE) 0 else app.versionCode
        val rows = (client.publicGet("rpc/list_offers?p_platform=${app.platform}&p_lang=${tr("ar", "en")}&p_version=$version") as? JsonArray)
            ?.mapNotNull { it as? JsonObject }.orEmpty()
        Result.success(rows.map { r ->
            Offer(
                id = r.s("id"),
                shopName = r.s("shop_name"),
                title = tr(r.s("title_ar"), r.s("title_en").ifBlank { r.s("title_ar") }),
                subtitle = tr(r.s("subtitle_ar"), r.s("subtitle_en").ifBlank { r.s("subtitle_ar") }),
                startsAtMs = isoToEpochMs(r.s("starts_at")),
                endsAtMs = r.s("ends_at").takeIf { it.length >= 16 }?.let(::isoToEpochMs),
                placeType = when (r.s("place_type")) { "restaurant" -> com.billsplitter.app.feature.offers.domain.model.PlaceType.Restaurant
                    "cafe" -> com.billsplitter.app.feature.offers.domain.model.PlaceType.Cafe; "other" -> com.billsplitter.app.feature.offers.domain.model.PlaceType.Other; else -> null },
                address = tr(r.s("address_ar"), r.s("address_en").ifBlank { r.s("address_ar") }),
                mapsUrl = r.s("maps_url").takeIf { it.startsWith("https://") },
                lat = r.s("lat").toDoubleOrNull(), lng = r.s("lng").toDoubleOrNull(),
                phone = r.s("phone"),
                details = tr(r.s("details_ar"), r.s("details_en").ifBlank { r.s("details_ar") }),
                badge = tr(r.s("badge_ar"), r.s("badge_en").ifBlank { r.s("badge_ar") }),
            )
        })
    } catch (e: CancellationException) { throw e } catch (e: Throwable) { Result.failure(e) }

    override suspend fun trackClick(id: String): Result<Unit> = try {
        client.rpc("track_offer_click", kotlinx.serialization.json.buildJsonObject { put("p_id", JsonPrimitive(id)) }); Result.success(Unit)
    } catch (e: CancellationException) { throw e } catch (e: Throwable) { Result.failure(e) }

    /** Parses the UTC date+time part of a Postgres timestamptz ("2026-12-15T10:00:00+00:00"); KMP-pure, no java.time. */
    private fun isoToEpochMs(iso: String): Long = runCatching {
        val y = iso.substring(0, 4).toLong(); val m = iso.substring(5, 7).toLong(); val d = iso.substring(8, 10).toLong()
        val hh = iso.substring(11, 13).toLong(); val mm = iso.substring(14, 16).toLong()
        val yy = if (m <= 2) y - 1 else y
        val era = (if (yy >= 0) yy else yy - 399) / 400
        val yoe = yy - era * 400
        val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        val days = era * 146097 + doe - 719468
        (days * 86_400L + hh * 3600 + mm * 60) * 1000
    }.getOrDefault(0L)

    private fun JsonObject.s(key: String): String = (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
}
