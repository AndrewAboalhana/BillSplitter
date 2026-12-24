/**
 * NotificationsRepositoryImpl — reads `public.notifications` (RLS = own rows) and calls `mark_notifications_read`.
 * Signed out → empty list. Picks the AR/EN text by the app language; parses timestamptz without java.time.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.data

import com.billsplitter.app.core.backend.SessionStore
import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.notifications.domain.model.AppNotification
import com.billsplitter.app.feature.notifications.domain.model.NotificationKind
import com.billsplitter.app.feature.notifications.domain.repository.NotificationsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

class NotificationsRepositoryImpl(
    private val client: SupabaseClient,
    private val sessions: SessionStore,
) : NotificationsRepository {

    override suspend fun latest(): Result<List<AppNotification>> = call {
        if (sessions.session.value == null) return@call emptyList()
        val rows = (client.get("notifications?select=id,kind,group_id,data,title_ar,title_en,body_ar,body_en,read_at,created_at&order=created_at.desc&limit=50") as? JsonArray)
            ?.mapNotNull { it as? JsonObject }.orEmpty()
        rows.map { r ->
            AppNotification(
                id = r.s("id"),
                kind = when (r.s("kind")) {
                    "settlement" -> NotificationKind.Settlement
                    "due_soon" -> NotificationKind.DueSoon
                    "reminder" -> NotificationKind.Reminder
                    "payment_claim" -> NotificationKind.PaymentClaim
                    "payment_rejected" -> NotificationKind.PaymentRejected
                    "announcement" -> NotificationKind.Announcement
                    else -> NotificationKind.ExpenseAdded
                },
                title = tr(r.s("title_ar"), r.s("title_en")),
                body = tr(r.s("body_ar"), r.s("body_en")),
                groupId = r.s("group_id").ifBlank { null },
                route = ((r["data"] as? kotlinx.serialization.json.JsonObject)?.get("route") as? kotlinx.serialization.json.JsonPrimitive)?.content.orEmpty(),
                createdAtMs = isoToEpochMs(r.s("created_at")),
                read = r.s("read_at").isNotBlank(),
            )
        }
    }

    override suspend fun markRead(ids: List<String>?): Result<Unit> = call {
        if (sessions.session.value == null) return@call
        client.rpc("mark_notifications_read", buildJsonObject {
            if (ids == null) put("p_ids", JsonNull) else put("p_ids", buildJsonArray { ids.forEach { add(JsonPrimitive(it)) } })
        })
        Unit
    }

    private suspend fun <T> call(block: suspend () -> T): Result<T> = try { Result.success(block()) }
        catch (e: CancellationException) { throw e } catch (e: Throwable) { Result.failure(e) }

    private fun JsonObject.s(key: String): String = (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

    private fun isoToEpochMs(iso: String): Long = runCatching {
        val y = iso.substring(0, 4).toLong(); val m = iso.substring(5, 7).toLong(); val d = iso.substring(8, 10).toLong()
        val hh = iso.substring(11, 13).toLong(); val mm = iso.substring(14, 16).toLong()
        val yy = if (m <= 2) y - 1 else y
        val era = (if (yy >= 0) yy else yy - 399) / 400
        val yoe = yy - era * 400
        val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        ((era * 146097 + doe - 719468) * 86_400L + hh * 3600 + mm * 60) * 1000
    }.getOrDefault(0L)
}
