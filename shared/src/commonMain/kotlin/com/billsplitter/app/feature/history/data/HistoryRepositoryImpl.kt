/**
 * HistoryRepositoryImpl
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.data

import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.feature.history.domain.HistoryRepository
import com.billsplitter.app.feature.history.domain.model.HistoryEntry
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
private data class PersonDto(val name: String, val total: Double)

@Serializable
private data class EntryDto(
    val id: Long, val createdAtMs: Long, val currency: String, val total: Double, val itemCount: Int, val people: List<PersonDto>,
    val merchant: String = "", // added later; old saved entries decode with "" (default)
    val includesMe: Boolean = false,
)

/** Local-only history in the key-value store (JSON). Bill photos are never stored, only names and totals. Capped at 100 entries. */
class HistoryRepositoryImpl(
    private val store: KeyValueStore,
    private val user: StateFlow<AuthUser?>,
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
    }
    override val entries: StateFlow<List<HistoryEntry>> = _entries.asStateFlow()

    override fun add(entry: HistoryEntry) {
        _entries.value = (listOf(entry) + _entries.value).take(MAX)
        save()
    }

    override fun remove(id: Long) {
        _entries.value = _entries.value.filterNot { it.id == id }
        save()
    }

    override fun restore(entry: HistoryEntry) {
        _entries.value = (_entries.value.filterNot { it.id == entry.id } + entry).sortedByDescending { it.createdAtMs }.take(MAX)
        save()
    }

    override fun clear() {
        _entries.value = emptyList()
        store.remove(key)
    }

    private fun load(): List<HistoryEntry> = runCatching {
        json.decodeFromString<List<EntryDto>>(store.getString(key).orEmpty().ifBlank { "[]" }).map { d ->
            HistoryEntry(d.id, d.createdAtMs, d.currency, d.total, d.itemCount, d.people.map { HistoryPerson(it.name, it.total) }, d.merchant, d.includesMe)
        }
    }.getOrDefault(emptyList())

    private fun save() {
        val dtos = _entries.value.map { e -> EntryDto(e.id, e.createdAtMs, e.currency, e.total, e.itemCount, e.people.map { PersonDto(it.name, it.total) }, e.merchant, e.includesMe) }
        store.putString(key, json.encodeToString(dtos))
    }

    private companion object { const val KEY = "bill_history_v1"; const val MAX = 100 }
}
