/**
 * HistoryRepositoryImpl
 *
 * Cloud: every bill is mirrored to the account (bill_history RPCs) and merged back on sign-in, so history
 * survives a reinstall / new phone. Best effort: offline changes upload on the next sync.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.data

import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.feature.history.domain.HistoryRepository
import com.billsplitter.app.feature.history.domain.model.HistoryEntry
import com.billsplitter.app.feature.history.domain.model.HistoryItem
import com.billsplitter.app.feature.history.domain.model.HistoryPerson
import com.billsplitter.app.feature.auth.domain.model.AuthUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class PersonDto(val name: String, val total: Double, val service: Double = 0.0, val vat: Double = 0.0, val me: Boolean = false)

/** Read by the server's get_analysis: [by] follows the order of the people. */
@Serializable
private data class ItemDto(val name: String, val price: Double, val qty: Int = 1, val by: List<Double> = emptyList())

@Serializable
private data class EntryDto(
    val id: Long, val createdAtMs: Long, val currency: String, val total: Double, val itemCount: Int, val people: List<PersonDto>,
    val merchant: String = "", // added later; old saved entries decode with "" (default)
    val includesMe: Boolean = false,
    val items: List<ItemDto> = emptyList(),
)

/** Local-only history in the key-value store (JSON). Bill photos are never stored, only names, items and totals. Capped at 100 entries. */
class HistoryRepositoryImpl(
    private val store: KeyValueStore,
    private val user: StateFlow<AuthUser?>,
    /** Cloud mirror (bill_history RPCs). Null in tests / when the backend isn't configured. */
    private val client: com.billsplitter.app.core.backend.SupabaseClient? = null,
) : HistoryRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private fun keyFor(u: AuthUser?) = if (u == null) KEY else "${KEY}_${u.id}"
    private var key = keyFor(user.value)

    private val json = Json { ignoreUnknownKeys = true }
    private val _entries = MutableStateFlow(load())

    init {
        // History belongs to the signed-in account: switching or leaving an account swaps the list.
        scope.launch {
            user.map { it?.id }.distinctUntilChanged().drop(1).collect {
                key = keyFor(user.value)
                _entries.value = load()
            }
        }
        // Cloud mirror: on every sign-in (and at start when already signed in) merge the account's saved bills
        // with this phone's, then upload the ones the cloud doesn't have yet.
        scope.launch { user.map { it?.id }.distinctUntilChanged().collect { if (it != null) sync() } }
    }

    private suspend fun sync() {
        val c = client ?: return
        val remote = runCatching {
            (c.rpc("list_bill_history") as? kotlinx.serialization.json.JsonArray).orEmpty().mapNotNull { row ->
                val p = (row as? kotlinx.serialization.json.JsonObject)?.get("payload") ?: return@mapNotNull null
                runCatching { json.decodeFromJsonElement(EntryDto.serializer(), p).toEntry() }.getOrNull()
            }
        }.getOrNull() ?: return
        val local = _entries.value
        val merged = (local + remote.filter { r -> local.none { it.id == r.id } }).sortedByDescending { it.createdAtMs }.take(MAX)
        if (merged != local) { _entries.value = merged; save() }
        local.filter { l -> remote.none { it.id == l.id } }.forEach { push(it) }
    }

    private suspend fun push(e: HistoryEntry) {
        val c = client ?: return
        if (user.value == null) return
        // A huge receipt (or a server that still has the old size cap) is saved without its items rather than not at all.
        upload(c, e).onFailure { if ((it as? com.billsplitter.app.core.backend.BackendException)?.code == "too_large") upload(c, e.copy(items = emptyList())) }
    }

    private suspend fun upload(c: com.billsplitter.app.core.backend.SupabaseClient, e: HistoryEntry) = runCatching {
        c.rpc("save_bill_history", kotlinx.serialization.json.buildJsonObject {
            put("p_local_id", kotlinx.serialization.json.JsonPrimitive(e.id))
            put("p_created_ms", kotlinx.serialization.json.JsonPrimitive(e.createdAtMs))
            put("p_payload", json.encodeToJsonElement(EntryDto.serializer(), e.toDto()))
        })
    }

    private fun remoteDelete(id: Long?) {
        val c = client ?: return
        if (user.value == null) return
        scope.launch {
            runCatching {
                c.rpc("delete_bill_history", kotlinx.serialization.json.buildJsonObject {
                    put("p_local_id", if (id == null) kotlinx.serialization.json.JsonNull else kotlinx.serialization.json.JsonPrimitive(id))
                })
            }
        }
    }
    override val entries: StateFlow<List<HistoryEntry>> = _entries.asStateFlow()

    override fun add(entry: HistoryEntry) {
        _entries.value = (listOf(entry) + _entries.value).take(MAX)
        save()
        scope.launch { push(entry) }
    }

    override fun remove(id: Long) {
        _entries.value = _entries.value.filterNot { it.id == id }
        save()
        remoteDelete(id)
    }

    override fun restore(entry: HistoryEntry) {
        _entries.value = (_entries.value.filterNot { it.id == entry.id } + entry).sortedByDescending { it.createdAtMs }.take(MAX)
        save()
        scope.launch { push(entry) }
    }

    override fun clear() {
        _entries.value = emptyList()
        store.remove(key)
        remoteDelete(null)
    }

    private fun load(): List<HistoryEntry> = runCatching {
        json.decodeFromString<List<EntryDto>>(store.getString(key).orEmpty().ifBlank { "[]" }).map { it.toEntry() }
    }.getOrDefault(emptyList())

    private fun save() {
        val dtos = _entries.value.map { it.toDto() }
        store.putString(key, json.encodeToString(dtos))
    }

    private fun EntryDto.toEntry() = HistoryEntry(id, createdAtMs, currency, total, itemCount, people.map { HistoryPerson(it.name, it.total, it.service, it.vat, it.me) }, merchant, includesMe, items.map { HistoryItem(it.name, it.price, it.qty, it.by) })
    private fun HistoryEntry.toDto() = EntryDto(id, createdAtMs, currency, total, itemCount, people.map { PersonDto(it.name, it.total, it.service, it.vat, it.isMe) }, merchant, includesMe, items.map { ItemDto(it.name, it.price, it.qty, it.by) })

    private companion object { const val KEY = "bill_history_v1"; const val MAX = 100 }
}
