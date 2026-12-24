/**
 * GroupsOverviewTest — Home's balances: loaded side by side, remembered per account, one failure never shown as "settled".
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups

import com.billsplitter.app.feature.groups.domain.model.GroupSummary
import com.billsplitter.app.feature.groups.domain.repository.GroupsOverviewCache
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository
import com.billsplitter.app.feature.groups.domain.usecase.GetGroupsOverviewUseCase
import com.billsplitter.app.feature.groups.domain.usecase.GroupOverview
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GroupsOverviewTest {
    private class MemoryCache : GroupsOverviewCache {
        var saved: Pair<String, List<GroupOverview>>? = null
        override fun read(userId: String) = saved?.takeIf { it.first == userId }?.second
        override fun write(userId: String, groups: List<GroupOverview>) { saved = userId to groups }
        override fun clear() { saved = null }
    }

    private class Repo(var failing: Set<String> = emptySet(), var offline: Boolean = false) : GroupsRepository by ItemSplitFlowTest.FakeGroups() {
        override suspend fun listGroups(): Result<List<GroupSummary>> =
            if (offline) Result.failure(Exception("network")) else Result.success((1..5).map { GroupSummary("g$it", "G$it", "EGP", 3) })
        override suspend fun getMyBalance(id: String): Result<Long> {
            delay(300)
            return if (id in failing) Result.failure(Exception("network")) else Result.success(id.drop(1).toLong() * 100)
        }
    }

    @Test
    fun balancesLoadSideBySide() = runTest {
        val list = GetGroupsOverviewUseCase(Repo(), MemoryCache())("me").getOrThrow()
        assertEquals(listOf(100L, 200L, 300L, 400L, 500L), list.map { it.myBalanceCents })
        assertEquals(300L, currentTime) // five groups cost one wait, not five
    }

    @Test
    fun failedBalanceKeepsItsLastValue() = runTest {
        val repo = Repo()
        val load = GetGroupsOverviewUseCase(repo, MemoryCache())
        load("me")
        repo.failing = setOf("g2")
        assertEquals(200L, load("me").getOrThrow()[1].myBalanceCents)
        assertNull(GetGroupsOverviewUseCase(repo, MemoryCache())("me").getOrThrow()[1].myBalanceCents)
    }

    @Test
    fun rememberedPerAccountAndForgottenOnSignOut() = runTest {
        val repo = Repo()
        val load = GetGroupsOverviewUseCase(repo, MemoryCache())
        assertNull(load.cached("me"))
        load("me")
        repo.offline = true
        assertTrue(load("me").isFailure)
        assertEquals(5, load.cached("me")?.size) // offline: Home still has the last known groups
        assertNull(load.cached("someone-else"))
        load.forget()
        assertNull(load.cached("me"))
    }
}
