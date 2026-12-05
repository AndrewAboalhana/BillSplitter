package com.billsplitter.app.feature.history.data

import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.feature.history.domain.HistoryRepository
import com.billsplitter.app.feature.history.domain.model.HistoryEntry
import com.billsplitter.app.feature.history.domain.model.HistoryPerson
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
)

/** Local-only history in the key-value store (JSON). Bill photos are never stored, only names and totals. Capped at 100 entries. */
class HistoryRepositoryImpl(private val store: KeyValueStore) : HistoryRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val _entries = MutableStateFlow(load())
    override val entries: StateFlow<List<HistoryEntry>> = _entries.asStateFlow()

    override fun add(entry: HistoryEntry) {
        _entries.value = (listOf(entry) + _entries.value).take(MAX)
        save()
    }

    override fun clear() {
        _entries.value = emptyList()
        store.remove(KEY)
    }

    private fun load(): List<HistoryEntry> = runCatching {
        json.decodeFromString<List<EntryDto>>(store.getString(KEY).orEmpty().ifBlank { "[]" }).map { d ->
            HistoryEntry(d.id, d.createdAtMs, d.currency, d.total, d.itemCount, d.people.map { HistoryPerson(it.name, it.total) })
        }
    }.getOrDefault(emptyList())

    private fun save() {
        val dtos = _entries.value.map { e -> EntryDto(e.id, e.createdAtMs, e.currency, e.total, e.itemCount, e.people.map { PersonDto(it.name, it.total) }) }
        store.putString(KEY, json.encodeToString(dtos))
    }

    private companion object { const val KEY = "bill_history_v1"; const val MAX = 100 }
}
