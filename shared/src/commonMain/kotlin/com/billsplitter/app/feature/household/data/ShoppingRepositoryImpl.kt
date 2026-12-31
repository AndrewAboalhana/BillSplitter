/**
 * ShoppingRepositoryImpl — «هات معاك» over the shop_* functions.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.household.domain.model.AddResult
import com.billsplitter.app.feature.household.domain.model.HomeOverview
import com.billsplitter.app.feature.household.domain.model.HomePrefs
import com.billsplitter.app.feature.household.domain.model.ShopDraft
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.ShoppingList
import com.billsplitter.app.feature.household.domain.model.Understood
import com.billsplitter.app.feature.household.domain.repository.ShoppingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Server call → [Result]; cancellation always goes through. */
internal inline fun <T> remote(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}

internal fun SupabaseClient.avatar(): AvatarUrl = { user, ver -> publicObjectUrl("avatars", "$user/avatar.jpg", ver) }

internal fun ShopDraft.toJson(): JsonObject = buildJsonObject {
    put("key", item.key); put("ar", item.nameAr); put("en", item.nameEn); put("place", item.place.key); put("qty", quantity.amount); put("unit", quantity.unit.key)
    // left out = unchanged on the server
    note?.let { put("note", it) }; urgent?.let { put("urgent", it) }; weekly?.let { put("weekly", it) }
}

@OptIn(ExperimentalEncodingApi::class)
class ShoppingRepositoryImpl(private val client: SupabaseClient) : ShoppingRepository {
    private suspend fun call(name: String, params: JsonObjectBuilder.() -> Unit = {}) = client.rpc(name, buildJsonObject(params))
    private fun strings(v: List<String>) = JsonArray(v.map { JsonPrimitive(it) })

    private val _homes = MutableStateFlow<List<HomeOverview>?>(null)
    override val homes: StateFlow<List<HomeOverview>?> = _homes.asStateFlow()
    override fun forget() { _homes.value = null }

    override suspend fun setHome(groupId: String, on: Boolean): Result<Unit> = remote { call("set_home_group") { put("p_group", groupId); put("p_on", on) }; Unit }
    override suspend fun prefs(): Result<HomePrefs> = remote {
        val o = call("get_home_prefs") as? JsonObject ?: error("bad_prefs")
        fun on(k: String) = (o[k] as? JsonPrimitive)?.contentOrNull != "false"
        HomePrefs(on("urgent"), on("items"), on("bills"), on("suggest"))
    }
    override suspend fun setPrefs(prefs: HomePrefs): Result<Unit> = remote { call("set_home_prefs") { put("p_urgent", prefs.urgent); put("p_items", prefs.items); put("p_bills", prefs.bills); put("p_suggest", prefs.suggest) }; Unit }
    override suspend fun overview(): Result<List<HomeOverview>> = remote { parseHomeOverview(call("get_home_overview") as? JsonArray ?: error("bad_overview")).also { _homes.value = it } }
    override suspend fun list(groupId: String): Result<ShoppingList> = remote { parseShopping(call("get_shopping") { put("p_group", groupId) } as? JsonObject ?: error("bad_list"), client.avatar()).also { l ->
        // the tab badge and the Home card follow without another request
        _homes.update { h -> h?.map { if (it.groupId == groupId) it.copy(count = l.open.size, itemKeys = l.open.take(4).map { i -> i.key }) else it } }
    } }

    override suspend fun photos(groupId: String, keys: List<String>): Result<Map<String, ByteArray>> = remote {
        val o = call("get_shop_photos") { put("p_group", groupId); put("p_keys", strings(keys)) } as? JsonObject
        o.orEmpty().mapNotNull { (k, v) -> (v as? JsonPrimitive)?.contentOrNull?.let { b64 -> runCatching { k to Base64.decode(b64) }.getOrNull() } }.toMap()
    }

    override suspend fun add(groupId: String, items: List<ShopDraft>): Result<AddResult> = remote {
        val o = call("shop_add") { put("p_group", groupId); put("p_items", JsonArray(items.map { it.toJson() })) } as? JsonObject ?: error("bad_add")
        AddResult((o["added"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0, (o["urgent_capped"] as? JsonPrimitive)?.contentOrNull == "true")
    }

    override suspend fun remove(itemId: String): Result<Unit> = remote { call("shop_remove") { put("p_item", itemId) }; Unit }
    override suspend fun restore(itemId: String): Result<Unit> = remote { call("shop_restore") { put("p_item", itemId) }; Unit }
    override suspend fun setGot(itemId: String, got: Boolean): Result<Unit> = remote { call("shop_got") { put("p_item", itemId); put("p_got", got) }; Unit }
    override suspend fun claim(itemId: String, on: Boolean): Result<Unit> = remote { call("shop_claim") { put("p_item", itemId); put("p_on", on) }; Unit }
    override suspend fun decline(itemId: String): Result<Unit> = remote { call("shop_decline") { put("p_item", itemId) }; Unit }
    override suspend fun swap(itemId: String, with: ShopDraft, ask: Boolean): Result<Unit> = remote { call("shop_swap") { put("p_item", itemId); put("p_with", with.toJson()); put("p_ask", ask) }; Unit }

    override suspend fun answerSwap(itemId: String, yes: Boolean): Result<Unit> = remote { call("shop_answer_swap") { put("p_item", itemId); put("p_yes", yes) }; Unit }

    override suspend fun saveOwn(groupId: String, name: String, place: ShopPlace, photo: ByteArray?, key: String?): Result<String> = remote {
        val r = call("shop_save_custom") { put("p_group", groupId); put("p_name", name); put("p_place", place.key); photo?.let { put("p_photo", Base64.encode(it)) }; key?.let { put("p_key", it) } }
        (r as? JsonPrimitive)?.contentOrNull ?: error("bad_key")
    }

    override suspend fun learnWord(groupId: String, phrase: String, key: String): Result<Unit> = remote { call("shop_learn_word") { put("p_group", groupId); put("p_phrase", phrase); put("p_key", key) }; Unit }
    override suspend fun understand(groupId: String, lines: List<String>): Result<List<Understood>> = remote {
        val o = client.callFunction("shop-understand", buildJsonObject { put("group_id", groupId); put("lines", strings(lines)) })
        (o["items"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }.mapNotNull { x ->
            fun s(k: String) = (x[k] as? JsonPrimitive)?.contentOrNull
            Understood(s("i")?.toIntOrNull() ?: return@mapNotNull null, s("key"), s("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null, ShopPlace.of(s("place").orEmpty()), s("note").orEmpty())
        }
    }

    override suspend fun startTrip(groupId: String, places: List<ShopPlace>, minutes: Int): Result<Unit> = remote { call("shop_start_trip") { put("p_group", groupId); put("p_places", strings(places.map { it.key })); put("p_minutes", minutes) }; Unit }
    override suspend fun endTrip(tripId: String, cents: Long?, split: Boolean): Result<Unit> = remote { call("shop_end_trip") { put("p_trip", tripId); cents?.let { put("p_cents", it) }; put("p_split", split) }; Unit }
    override suspend fun answerSuggestion(groupId: String, keys: List<String>, stillHave: Boolean): Result<Unit> = remote { call("shop_answer_suggestion") { put("p_group", groupId); put("p_keys", strings(keys)); put("p_have", stillHave) }; Unit }
}
