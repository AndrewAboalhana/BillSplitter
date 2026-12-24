/**
 * SettleRepositoryImpl — [SettleRepository] over the settle RPCs. One request loads the whole screen.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settle.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.groups.domain.model.Member
import com.billsplitter.app.feature.settle.domain.model.ClaimResult
import com.billsplitter.app.feature.settle.domain.model.SettleClaim
import com.billsplitter.app.feature.settle.domain.model.SettleGroup
import com.billsplitter.app.feature.settle.domain.repository.SettleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

class SettleRepositoryImpl(private val client: SupabaseClient) : SettleRepository {

    override suspend fun overview(): Result<List<SettleGroup>> = call {
        client.rpc("settle_overview", buildJsonObject { }).rows().map { g ->
            val members = g["members"].rows()
            SettleGroup(
                id = g.str("id"), name = g.str("name"), icon = g.str("icon").ifBlank { "sparkle" }, currency = g.str("currency").ifBlank { "EGP" },
                iOwn = g.bool("i_own"),
                members = members.map { m ->
                    val ver = m.prim("avatar_ver")?.intOrNull ?: 0
                    Member(
                        id = m.str("id"), name = m.str("name"), isGhost = m.bool("is_ghost"), isMe = m.bool("is_me"), isOwner = false,
                        balanceCents = m.long("balance_cents"), instapayAddress = m.str("instapay").ifBlank { null },
                        avatarUrl = if (ver > 0) client.publicObjectUrl("avatars", "${m.str("user_id")}/avatar.jpg", ver) else null,
                    )
                },
                claims = g["claims"].rows().map { SettleClaim(it.str("id"), it.str("from"), it.str("to"), it.long("amount_cents"), it.bool("can_nudge")) },
                remindedIds = members.filter { it.bool("reminded") }.map { it.str("id") }.toSet(),
            )
        }
    }

    override suspend fun claimPayment(groupId: String, toId: String, amountCents: Long): Result<ClaimResult> = call {
        val r = client.rpc("claim_payment", buildJsonObject { put("p_group", groupId); put("p_to", toId); put("p_amount_cents", amountCents) })
        if ((r as? JsonPrimitive)?.contentOrNull == "recorded") ClaimResult.Recorded else ClaimResult.Waiting
    }

    override suspend fun respond(claimId: String, received: Boolean): Result<Unit> = call {
        client.rpc("respond_claim", buildJsonObject { put("p_claim", claimId); put("p_received", received) }); Unit
    }

    override suspend fun cancel(claimId: String): Result<Unit> = call { client.rpc("cancel_claim", buildJsonObject { put("p_claim", claimId) }); Unit }

    override suspend fun nudge(claimId: String): Result<Boolean> = call {
        (client.rpc("nudge_claim", buildJsonObject { put("p_claim", claimId) }) as? JsonPrimitive)?.booleanOrNull ?: false
    }

    override suspend fun markReceived(groupId: String, fromId: String, amountCents: Long): Result<Unit> = call {
        client.rpc("mark_received", buildJsonObject { put("p_group", groupId); put("p_from", fromId); put("p_amount_cents", amountCents) }); Unit
    }

    private suspend inline fun <T> call(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun JsonElement?.rows(): List<JsonObject> = (this as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
    private fun JsonObject.prim(key: String): JsonPrimitive? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }
    private fun JsonObject.str(key: String): String = prim(key)?.contentOrNull.orEmpty()
    private fun JsonObject.bool(key: String): Boolean = prim(key)?.booleanOrNull ?: false
    private fun JsonObject.long(key: String): Long = prim(key)?.longOrNull ?: 0L
}
