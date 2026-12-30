/**
 * GroupsRepositoryImpl
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.data

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.core.backend.SessionStore
import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.groups.domain.ExpensePart
import com.billsplitter.app.feature.groups.domain.model.GroupDetail
import com.billsplitter.app.feature.groups.domain.model.GroupExpense
import com.billsplitter.app.feature.groups.domain.model.GroupSettlement
import com.billsplitter.app.feature.groups.domain.model.GroupSummary
import com.billsplitter.app.feature.groups.domain.model.InvitePreview
import com.billsplitter.app.feature.groups.domain.model.Member
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** Reads through PostgREST (RLS applies), writes only through the RPCs in supabase/migrations. */
class GroupsRepositoryImpl(
    private val client: SupabaseClient,
    private val sessions: SessionStore,
) : GroupsRepository {

    private val _active = MutableStateFlow<String?>(null)
    override val activeGroupId: StateFlow<String?> = _active.asStateFlow()
    override fun openGroup(id: String) { _active.value = id }

    override suspend fun listGroups(): Result<List<GroupSummary>> = call {
        val me = sessions.session.value?.userId
        val owned = if (me == null) emptySet() else runCatching {
            client.get("group_members?select=group_id&user_id=eq.$me&role=eq.owner").rows().map { it.str("group_id") }.toSet()
        }.getOrDefault(emptySet())
        (runCatching { client.get("groups?select=id,name,currency,icon,group_members(count),expenses(count)&group_members.removed_at=is.null&order=created_at.desc") }
            // Backend without the icon column yet (migration not applied) → load without it instead of failing.
            .getOrElse { client.get("groups?select=id,name,currency,group_members(count)&order=created_at.desc") }).rows().map { g ->
            GroupSummary(
                id = g.str("id"),
                name = g.str("name"),
                currency = g.str("currency").ifBlank { "EGP" },
                memberCount = g["group_members"]?.jsonArray?.firstOrNull()?.jsonObject?.get("count")?.jsonPrimitive?.intOrNull ?: 0,
                icon = g.str("icon").ifBlank { "sparkle" },
                expenseCount = g["expenses"]?.jsonArray?.firstOrNull()?.jsonObject?.get("count")?.jsonPrimitive?.intOrNull,
                iOwn = g.str("id") in owned,
            )
        }
    }

    override suspend fun getMyBalance(id: String): Result<Long> = call {
        val me = sessions.session.value?.userId ?: throw BackendException("unauthorized", 401)
        val mine = client.rpc("get_group_balances", buildJsonObject { put("p_group", id) }).rows().firstOrNull { it.str("user_id") == me } ?: throw BackendException("forbidden")
        mine["balance_cents"]?.jsonPrimitive?.longOrNull ?: 0L
    }

    override suspend fun getGroup(id: String): Result<GroupDetail> = call {
        val me = sessions.session.value?.userId ?: throw BackendException("unauthorized", 401)
        val info = client.get("groups?select=id,name,currency,settle_due_date&id=eq.$id").rows().firstOrNull() ?: throw BackendException("not_found")
        val roles = runCatching { client.get("group_members?select=id,user_id,role,removed_at&group_id=eq.$id") }
            .getOrElse { client.get("group_members?select=id,user_id,role&group_id=eq.$id") }.rows() // before the remove_name_only migration
        val removed = roles.filter { it.optStr("removed_at") != null }.map { it.str("id") }.toSet()
        val owners = roles.filter { it.str("role") == "owner" }.map { it.str("id") }.toSet()
        val balances = client.rpc("get_group_balances", buildJsonObject { put("p_group", id) }).rows()
        val profileRows = runCatching { client.rpc("group_member_usernames", buildJsonObject { put("p_group", id) }).rows() }.getOrDefault(emptyList())
        val usernames = profileRows.associate { it.str("user_id") to it.optStr("username") }
        val avatars = profileRows.mapNotNull { r ->
            val v = r["avatar_ver"]?.jsonPrimitive?.intOrNull ?: 0
            if (v > 0) r.str("user_id") to client.publicObjectUrl("avatars", "${r.str("user_id")}/avatar.jpg", v) else null
        }.toMap()
        val members = balances.map { b ->
            Member(
                id = b.str("member_id"),
                name = b.str("display_name"),
                isGhost = b["is_ghost"]?.jsonPrimitive?.booleanOrNull ?: false,
                isMe = b.str("user_id") == me,
                isOwner = b.str("member_id") in owners,
                balanceCents = b["balance_cents"]?.jsonPrimitive?.longOrNull ?: 0L,
                instapayAddress = b.optStr("instapay_address"),
                username = b.optStr("user_id")?.let { usernames[it] },
                avatarUrl = b.optStr("user_id")?.let { avatars[it] },
            )
        }
        val myMember = members.firstOrNull { it.isMe } ?: throw BackendException("forbidden")
        val names = members.associate { it.id to it.name }
        val nameByUser = balances.mapNotNull { b -> b.optStr("user_id")?.let { u -> u to b.str("display_name") } }.toMap()
        val memberIdByUser = balances.mapNotNull { b -> b.optStr("user_id")?.let { u -> u to b.str("member_id") } }.toMap()
        val expenses = client.get(
            "expenses?select=id,title,amount_cents,paid_by,expense_date,created_by,expense_payers(member_id,paid_cents),expense_splits(member_id,share_cents)&group_id=eq.$id&order=expense_date.desc,created_at.desc&limit=100",
        ).rows().map { e ->
            GroupExpense(
                id = e.str("id"),
                title = e.str("title"),
                amountCents = e["amount_cents"]?.jsonPrimitive?.longOrNull ?: 0L,
                paidById = e.str("paid_by"),
                paidByName = (e["expense_payers"] as? JsonArray).orEmpty().mapNotNull { x -> (x as? JsonObject)?.str("member_id")?.let { names[it] } }
                    .let { list -> if (list.size > 1) list.joinToString(" + ") else names[e.str("paid_by")] ?: "—" },
                date = e.str("expense_date"),
                canDelete = myMember.isOwner || e.str("created_by") == me,
                payers = (e["expense_payers"] as? JsonArray).orEmpty().mapNotNull { x -> (x as? JsonObject)?.let { o -> (names[o.str("member_id")] ?: "—") to (o["paid_cents"]?.jsonPrimitive?.longOrNull ?: 0L) } }
                    .ifEmpty { listOf((names[e.str("paid_by")] ?: "—") to (e["amount_cents"]?.jsonPrimitive?.longOrNull ?: 0L)) },
                shares = (e["expense_splits"] as? JsonArray).orEmpty().mapNotNull { x -> (x as? JsonObject)?.let { o -> (names[o.str("member_id")] ?: "—") to (o["share_cents"]?.jsonPrimitive?.longOrNull ?: 0L) } }
                    .sortedByDescending { it.second },
                addedByName = e.optStr("created_by")?.takeIf { memberIdByUser[it] != e.str("paid_by") }?.let { nameByUser[it] },
            )
        }
        val settlements = client.get(
            "settlements?select=id,from_member,to_member,amount_cents,created_at&group_id=eq.$id&order=created_at.desc&limit=50",
        ).rows().map { s ->
            GroupSettlement(
                id = s.str("id"),
                fromName = names[s.str("from_member")] ?: "—",
                toName = names[s.str("to_member")] ?: "—",
                amountCents = s["amount_cents"]?.jsonPrimitive?.longOrNull ?: 0L,
                date = s.str("created_at").take(10),
            )
        }
        GroupDetail(
            id = info.str("id"), name = info.str("name"), currency = info.str("currency").ifBlank { "EGP" },
            // Removed members only lend their name to old expenses, unless a later change left them with a balance.
            members = members.filterNot { it.id in removed && it.balanceCents == 0L }, expenses = expenses, settlements = settlements,
            myMemberId = myMember.id, iAmOwner = myMember.isOwner,
            dueDate = info.optStr("settle_due_date"),
            writable = runCatching { client.rpc("group_writable", buildJsonObject { put("p_group", id) }).jsonPrimitive.booleanOrNull }.getOrNull() ?: true,
        )
    }

    override suspend fun createGroup(name: String, icon: String): Result<String> = call {
        val id = client.rpc("create_group", buildJsonObject { put("p_name", name) }).jsonPrimitive.content
        // Icon is a second call so create_group (and its group limit) stays untouched; a failure keeps the default icon.
        if (icon != "sparkle") runCatching { client.rpc("set_group_icon", buildJsonObject { put("p_group", id); put("p_icon", icon) }) }
        id
    }

    override suspend fun addGhostMember(groupId: String, name: String): Result<String> = call {
        client.rpc("add_ghost_member", buildJsonObject { put("p_group", groupId); put("p_name", name) }).jsonPrimitive.content
    }

    override suspend fun createInvite(groupId: String, ghostMemberId: String?): Result<String> = call {
        client.rpc("create_invite", buildJsonObject {
            put("p_group", groupId)
            if (ghostMemberId != null) put("p_ghost", ghostMemberId)
        }).jsonPrimitive.content
    }

    override suspend fun revokeInvites(groupId: String): Result<Unit> = call {
        client.rpc("revoke_invites", buildJsonObject { put("p_group", groupId) }); Unit
    }

    override suspend fun previewInvite(code: String): Result<InvitePreview> = call {
        val r = client.rpc("preview_invite", buildJsonObject { put("p_code", code) }).jsonObject.requireOk()
        InvitePreview(
            groupId = r.str("group_id"),
            groupName = r.str("group_name"),
            memberCount = r["member_count"]?.jsonPrimitive?.intOrNull ?: 0,
            ghostName = r["ghost_name"]?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.jsonPrimitive?.contentOrNull,
            alreadyMember = r["already_member"]?.jsonPrimitive?.booleanOrNull ?: false,
            inviterName = r["inviter_name"]?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.jsonPrimitive?.contentOrNull?.ifBlank { null },
        )
    }

    override suspend fun joinGroup(code: String): Result<String> = call {
        client.rpc("join_group", buildJsonObject { put("p_code", code) }).jsonObject.requireOk().str("group_id")
    }

    override suspend fun leaveGroup(groupId: String): Result<Unit> = call {
        client.rpc("leave_group", buildJsonObject { put("p_group", groupId) }); Unit
    }

    override suspend fun sendReminders(groupId: String, memberId: String?): Result<Int> = call {
        val r = client.rpc("send_reminders", buildJsonObject { put("p_group", groupId); if (memberId != null) put("p_member", memberId) })
        (r as? JsonPrimitive)?.intOrNull ?: 0
    }

    override suspend fun removeMember(groupId: String, memberId: String): Result<Boolean> = call {
        // Older backend returned void (null) → treat as deleted; new one returns 'deleted' / 'kept_as_name'.
        val r = client.rpc("remove_member", buildJsonObject { put("p_group", groupId); put("p_member", memberId) })
        (r as? JsonPrimitive)?.contentOrNull != "kept_as_name"
    }

    @OptIn(kotlin.time.ExperimentalTime::class)
    override suspend fun findRecentSameAmount(groupId: String, amountCents: Long): Result<String?> = call {
        val since = kotlin.time.Instant.fromEpochMilliseconds(kotlin.time.Clock.System.now().toEpochMilliseconds() - 86_400_000L).toString()
        client.get("expenses?select=title&group_id=eq.$groupId&amount_cents=eq.$amountCents&created_at=gte.$since&order=created_at.desc&limit=1")
            .rows().firstOrNull()?.str("title")
    }

    override suspend fun createExpense(
        groupId: String, title: String, amountCents: Long, payers: Map<String, Long>, splits: Map<String, Long>, parts: List<ExpensePart>,
    ): Result<Unit> = call {
        val splitsJson = buildJsonArray {
            splits.forEach { (member, share) -> add(buildJsonObject { put("member_id", member); put("share_cents", share) }) }
        }
        val created = if (payers.size == 1) {
            client.rpc("create_expense", buildJsonObject {
                put("p_group", groupId); put("p_title", title); put("p_amount_cents", amountCents)
                put("p_paid_by", payers.keys.first()); put("p_splits", splitsJson)
            })
        } else {
            client.rpc("create_expense_multi", buildJsonObject {
                put("p_group", groupId); put("p_title", title); put("p_amount_cents", amountCents)
                put("p_payers", buildJsonArray {
                    payers.forEach { (member, paid) -> add(buildJsonObject { put("member_id", member); put("paid_cents", paid) }) }
                })
                put("p_splits", splitsJson)
            })
        }
        val id = (created as? JsonPrimitive)?.contentOrNull
        if (id != null && parts.isNotEmpty()) try {
            client.rpc("set_expense_items", buildJsonObject {
                put("p_expense", id)
                put("p_items", buildJsonArray {
                    parts.forEach { p ->
                        add(buildJsonObject {
                            put("member_id", p.memberId); put("kind", p.kind.key); put("name", p.name); put("units", p.units)
                            put("unit_cents", p.unitCents); put("amount_cents", p.amountCents)
                        })
                    }
                })
            })
        } catch (e: CancellationException) { throw e } catch (_: Exception) { /* the expense itself is saved */ }
        Unit
    }

    override suspend fun deleteExpense(expenseId: String): Result<Unit> = call {
        client.rpc("delete_expense", buildJsonObject { put("p_expense", expenseId) }); Unit
    }

    override suspend fun recordSettlement(groupId: String, fromId: String, toId: String, amountCents: Long): Result<Unit> = call {
        client.rpc("record_settlement", buildJsonObject {
            put("p_group", groupId); put("p_from", fromId); put("p_to", toId); put("p_amount_cents", amountCents)
        }); Unit
    }

    override suspend fun setGroupDueDate(groupId: String, isoDate: String?): Result<Unit> = call {
        client.rpc("set_group_due_date", buildJsonObject { put("p_group", groupId); put("p_date", isoDate) }); Unit
    }

    override suspend fun setInstapayAddress(address: String): Result<Unit> = call {
        client.rpc("set_instapay_address", buildJsonObject { put("p_address", address) }); Unit
    }

    override suspend fun getMyInstapayAddress(): Result<String> = call {
        val me = sessions.session.value?.userId ?: throw BackendException("unauthorized", 401)
        client.get("profiles?select=instapay_address&id=eq.$me").rows().firstOrNull()?.optStr("instapay_address").orEmpty()
    }

    private suspend inline fun <T> call(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun JsonElement.rows(): List<JsonObject> = (this as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()

private fun JsonObject.str(key: String): String = (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

/** preview_invite / join_group return {"ok": false, "error": "..."} instead of raising, so throttling still counts. */
private fun JsonObject.requireOk(): JsonObject {
    if (this["ok"]?.jsonPrimitive?.booleanOrNull != true) throw BackendException(str("error").ifBlank { "invalid_invite" })
    return this
}

private fun JsonObject.optStr(key: String): String? =
    (this[key] as? JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.contentOrNull?.takeIf { it.isNotBlank() }
