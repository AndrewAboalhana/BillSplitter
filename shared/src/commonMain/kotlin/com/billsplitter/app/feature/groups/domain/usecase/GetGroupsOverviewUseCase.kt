/**
 * GetGroupsOverviewUseCase — loads every group the user belongs to together with *their own* balance in it.
 *
 * Used by the Home screen ("Your groups" tiles + the total-balance hero). Balances load side by side with one small
 * request per group, so Home doesn't get slower with every group. A balance that fails to load keeps its last known
 * value (null when there is none), so one bad group never empties Home.
 * The result is remembered per account: [cached] gives it back at the next launch while the fresh one loads.
 * Money stays in integer cents (positive = owed to me, negative = I owe).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.model.GroupSummary
import com.billsplitter.app.feature.groups.domain.repository.GroupsOverviewCache
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** One group as shown on Home: the summary plus my balance in cents (null = couldn't load). */
data class GroupOverview(val group: GroupSummary, val myBalanceCents: Long?)

class GetGroupsOverviewUseCase(private val repository: GroupsRepository, private val cache: GroupsOverviewCache) {
    suspend operator fun invoke(userId: String): Result<List<GroupOverview>> = repository.listGroups().map { groups ->
        val last = cache.read(userId).orEmpty().associate { it.group.id to it.myBalanceCents }
        coroutineScope {
            groups.map { g -> async { GroupOverview(g, repository.getMyBalance(g.id).getOrElse { last[g.id] }) } }.awaitAll()
        }.also { cache.write(userId, it) }
    }

    /** What Home showed last time for this account; null = never loaded on this phone. */
    fun cached(userId: String): List<GroupOverview>? = cache.read(userId)

    /** Sign-out: the next account must not find these balances on the phone. */
    fun forget() = cache.clear()
}
