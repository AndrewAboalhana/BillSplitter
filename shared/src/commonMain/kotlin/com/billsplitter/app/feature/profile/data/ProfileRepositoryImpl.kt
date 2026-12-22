/**
 * ProfileRepositoryImpl
 *
 * Profile RPCs (get_my_profile, get_public_profile, update_profile, …) plus the avatar in Storage
 * (avatars/<uid>/avatar.jpg, public-read; set_avatar bumps the cache-busting version).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.data

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.profile.domain.model.Badge
import com.billsplitter.app.feature.profile.domain.model.MyProfile
import com.billsplitter.app.feature.profile.domain.model.ProfileAccent
import com.billsplitter.app.feature.profile.domain.model.ProfileEdit
import com.billsplitter.app.feature.profile.domain.model.ProfileStats
import com.billsplitter.app.feature.profile.domain.model.ProfileTitle
import com.billsplitter.app.feature.profile.domain.model.PublicProfile
import com.billsplitter.app.feature.profile.domain.model.ReportReason
import com.billsplitter.app.feature.profile.domain.model.SharedGroup
import com.billsplitter.app.feature.profile.domain.repository.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

class ProfileRepositoryImpl(
    private val client: SupabaseClient,
    private val groups: com.billsplitter.app.feature.groups.domain.repository.GroupsRepository,
) : ProfileRepository {

    override suspend fun getMine(): Result<MyProfile> = call {
        val o = client.rpc("get_my_profile") as? JsonObject ?: throw BackendException("bad_response")
        val id = o.str("id").orEmpty()
        MyProfile(
            id = id,
            name = o.str("name").orEmpty(),
            username = o.str("username"),
            email = o.str("email"),
            title = ProfileTitle.of(o.str("title")),
            accent = ProfileAccent.of(o.str("accent")),
            avatarUrl = avatarUrl(id, o.int("avatar_ver")),
            isPrivate = o.bool("private"),
            instapay = o.str("instapay").orEmpty(),
            isPro = o.bool("pro"),
            since = o.int("since"),
            groups = o.int("groups"),
            friends = o.int("friends"),
            monthCents = o.long("month_cents"),
            prevMonthCents = o.long("prev_month_cents"),
            topPartner = o.str("top_partner"),
            stats = stats(o),
        )
    }

    override suspend fun getPublic(username: String): Result<PublicProfile?> = call {
        val o = client.rpc("get_public_profile", buildJsonObject { put("p_username", username) }) as? JsonObject
        if (o == null || !o.bool("found")) return@call null
        val id = o.str("id").orEmpty()
        PublicProfile(
            id = id,
            name = o.str("name").orEmpty(),
            username = o.str("username").orEmpty(),
            avatarUrl = avatarUrl(id, o.int("avatar_ver")),
            isPro = o.bool("pro"),
            title = ProfileTitle.of(o.str("title")),
            accent = ProfileAccent.of(o.str("accent")),
            since = o.int("since"),
            instapay = o.str("instapay")?.takeIf { it.isNotBlank() },
            sharedGroups = (o["shared_groups"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }.map {
                SharedGroup(it.str("id").orEmpty(), it.str("name").orEmpty(), it.str("icon") ?: "sparkle", it.int("members"))
            },
            isMe = o.bool("is_me"),
            stats = stats(o),
        )
    }

    override suspend fun isUsernameAvailable(username: String): Result<Boolean> = call {
        (client.rpc("username_available", buildJsonObject { put("p_username", username) }) as? JsonPrimitive)?.booleanOrNull == true
    }

    override suspend fun update(edit: ProfileEdit): Result<Unit> = call {
        client.rpc("update_profile", buildJsonObject {
            put("p_name", edit.name)
            if (edit.username.isBlank()) put("p_username", JsonNull) else put("p_username", edit.username)
            put("p_title", edit.title?.key)
            put("p_accent", edit.accent?.key)
            put("p_private", edit.isPrivate)
        }); Unit
    }

    override suspend fun setAvatar(jpeg: ByteArray?): Result<Unit> = call {
        val uid = client.currentUserId ?: throw BackendException("unauthorized", 401)
        if (jpeg != null) client.uploadObject(BUCKET, "$uid/avatar.jpg", jpeg, "image/jpeg")
        else client.deleteObject(BUCKET, "$uid/avatar.jpg")
        client.rpc("set_avatar", buildJsonObject { put("p_has", jpeg != null) }); Unit
    }

    override suspend fun setInstapay(address: String): Result<Unit> = groups.setInstapayAddress(address)

    override suspend fun report(userId: String, reason: ReportReason): Result<Unit> = call {
        client.rpc("report_profile", buildJsonObject { put("p_target", userId); put("p_reason", reason.key) }); Unit
    }

    override suspend fun block(userId: String, block: Boolean): Result<Unit> = call {
        client.rpc("block_profile", buildJsonObject { put("p_target", userId); put("p_block", block) }); Unit
    }

    private fun avatarUrl(id: String, ver: Int): String? =
        if (ver > 0 && id.isNotBlank()) client.publicObjectUrl(BUCKET, "$id/avatar.jpg", ver) else null

    private fun stats(o: JsonObject) = ProfileStats(
        expenses = o.int("expenses"),
        streak = o.int("streak"),
        level = o.int("level").coerceAtLeast(1),
        levelProgress = (o["level_progress"] as? JsonPrimitive)?.doubleOrNull?.toFloat() ?: 0f,
        badges = (o["badges"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }.map {
            Badge(it.str("key").orEmpty(), it.bool("got"), it.int("progress"), it.int("goal").coerceAtLeast(1))
        },
    )

    private inline fun <T> call(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private companion object { const val BUCKET = "avatars" }
}

private fun JsonObject.str(k: String): String? = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull
private fun JsonObject.bool(k: String): Boolean = (this[k] as? JsonPrimitive)?.booleanOrNull == true
private fun JsonObject.long(k: String): Long = (this[k] as? JsonPrimitive)?.longOrNull ?: (this[k] as? JsonPrimitive)?.doubleOrNull?.toLong() ?: 0L
private fun JsonObject.int(k: String): Int = long(k).toInt()
