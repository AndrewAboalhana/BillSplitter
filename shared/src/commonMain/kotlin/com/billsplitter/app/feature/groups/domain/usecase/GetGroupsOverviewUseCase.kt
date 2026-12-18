/**
 * GetGroupsOverviewUseCase — loads every group the user belongs to together with *their own* balance in it.
 *
 * Used by the Home screen ("Your groups" tiles + the total-balance hero). For each group it fetches the detail
 * (members + balances from the `get_group_balances` RPC) and keeps only the signed-in member's balance.
 * A group whose detail fails to load is still returned with a null balance, so one bad group never empties Home.
 * Money stays in integer cents (positive = owed to me, negative = I owe).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.model.GroupSummary
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

/** One group as shown on Home: the summary plus my balance in cents (null = couldn't load). */
data class GroupOverview(val group: GroupSummary, val myBalanceCents: Long?)

class GetGroupsOverviewUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(): Result<List<GroupOverview>> = repository.listGroups().map { groups ->
        groups.map { g ->
            val mine = repository.getGroup(g.id).getOrNull()?.members?.firstOrNull { it.isMe }?.balanceCents
            GroupOverview(g, mine)
        }
    }
}
