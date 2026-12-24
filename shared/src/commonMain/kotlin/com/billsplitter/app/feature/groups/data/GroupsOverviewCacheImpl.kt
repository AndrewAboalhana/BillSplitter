/**
 * GroupsOverviewCacheImpl — [GroupsOverviewCache] as one JSON value in the key-value store.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.data

import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.feature.groups.domain.model.GroupSummary
import com.billsplitter.app.feature.groups.domain.repository.GroupsOverviewCache
import com.billsplitter.app.feature.groups.domain.usecase.GroupOverview
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class CachedGroup(
    val id: String, val name: String, val currency: String, val memberCount: Int, val icon: String,
    val expenseCount: Int? = null, val iOwn: Boolean = false, val balanceCents: Long? = null,
)

@Serializable
private data class CachedOverview(val userId: String, val groups: List<CachedGroup>)

class GroupsOverviewCacheImpl(private val store: KeyValueStore) : GroupsOverviewCache {
    private val json = Json { ignoreUnknownKeys = true }

    override fun read(userId: String): List<GroupOverview>? = runCatching {
        store.getString(KEY)?.let { json.decodeFromString(CachedOverview.serializer(), it) }
    }.getOrNull()?.takeIf { it.userId == userId }?.groups?.map { g ->
        GroupOverview(GroupSummary(g.id, g.name, g.currency, g.memberCount, g.icon, g.expenseCount, g.iOwn), g.balanceCents)
    }

    override fun write(userId: String, groups: List<GroupOverview>) {
        val dto = CachedOverview(userId, groups.map { (g, cents) -> CachedGroup(g.id, g.name, g.currency, g.memberCount, g.icon, g.expenseCount, g.iOwn, cents) })
        store.putString(KEY, json.encodeToString(CachedOverview.serializer(), dto))
    }

    override fun clear() = store.remove(KEY)

    private companion object { const val KEY = "groups_overview_v1" }
}
