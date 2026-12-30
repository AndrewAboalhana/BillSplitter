/**
 * GroupSummaryRepositoryImpl — get_group_summary / get_member_summary → domain. The parsers are internal for the unit test.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.groupsummary.domain.model.GroupSpending
import com.billsplitter.app.feature.groupsummary.domain.model.MemberDetail
import com.billsplitter.app.feature.groupsummary.domain.model.MemberSpending
import com.billsplitter.app.feature.groupsummary.domain.model.MemberTransfer
import com.billsplitter.app.feature.groupsummary.domain.model.PaidExpense
import com.billsplitter.app.feature.groupsummary.domain.model.ShareExpense
import com.billsplitter.app.feature.groupsummary.domain.model.SharePart
import com.billsplitter.app.feature.groupsummary.domain.repository.GroupSummaryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

class GroupSummaryRepositoryImpl(private val client: SupabaseClient) : GroupSummaryRepository {
    override suspend fun group(groupId: String, from: String?): Result<GroupSpending> = call {
        val res = client.rpc("get_group_summary", buildJsonObject { put("p_group", groupId); if (from != null) put("p_from", from) })
        parseGroupSpending(res as? JsonObject ?: error("bad_summary")) { user, ver -> client.publicObjectUrl("avatars", "$user/avatar.jpg", ver) }
    }

    override suspend fun member(groupId: String, memberId: String, from: String?): Result<MemberDetail> = call {
        val res = client.rpc("get_member_summary", buildJsonObject { put("p_group", groupId); put("p_member", memberId); if (from != null) put("p_from", from) })
        parseMemberDetail(res as? JsonObject ?: error("bad_summary"))
    }

    private inline fun <T> call(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun JsonObject.str(k: String): String = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull.orEmpty()
private fun JsonObject.long(k: String): Long = str(k).toDoubleOrNull()?.toLong() ?: 0L
private fun JsonObject.int(k: String): Int = long(k).toInt()
private fun JsonObject.bool(k: String): Boolean = str(k) == "true"
private fun JsonObject.rows(k: String): List<JsonObject> = (this[k] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }

internal fun parseGroupSpending(o: JsonObject, avatarUrl: (userId: String, version: Int) -> String?): GroupSpending = GroupSpending(
    name = o.str("name"), currency = o.str("currency").ifBlank { "EGP" }, totalCents = o.long("total_cents"), expenseCount = o.int("count"),
    members = o.rows("members").map { m ->
        MemberSpending(
            id = m.str("id"), name = m.str("name"), isMe = m.bool("me"),
            avatarUrl = m.int("avatar_ver").takeIf { it > 0 }?.let { avatarUrl(m.str("user_id"), it) },
            paidCents = m.long("paid_cents"), shareCents = m.long("share_cents"), balanceCents = m.long("balance_cents"),
        )
    },
)

internal fun parseMemberDetail(o: JsonObject): MemberDetail = MemberDetail(
    paidCents = o.long("paid_cents"), shareCents = o.long("share_cents"), balanceCents = o.long("balance_cents"),
    paid = o.rows("paid").map { PaidExpense(it.str("id"), it.str("title"), it.str("date"), it.str("k"), it.long("cents"), it.long("total_cents")) },
    share = o.rows("share").map { e ->
        ShareExpense(
            e.str("id"), e.str("title"), e.str("date"), e.str("k"), e.long("cents"), e.int("people"),
            e.rows("items").map { SharePart(it.str("kind"), it.str("name"), it.str("units").toDoubleOrNull() ?: 1.0, it.long("cents")) },
        )
    },
    transfers = o.rows("transfers").map { MemberTransfer(it.str("name"), it.long("cents")) },
)
