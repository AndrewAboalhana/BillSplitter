/**
 * GroupLogicTest
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups

import com.billsplitter.app.feature.groups.domain.model.Member
import com.billsplitter.app.feature.groups.domain.usecase.SplitEquallyUseCase
import com.billsplitter.app.feature.groups.domain.usecase.SuggestSettlementsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GroupLogicTest {
    private fun m(id: String, balance: Long) = Member(id, id, isGhost = false, isMe = false, isOwner = false, balanceCents = balance)

    @Test fun splitSumsExactlyAndGivesLeftoverToFirst() {
        val s = SplitEquallyUseCase()(10000, listOf("a", "b", "c"))
        assertEquals(10000L, s.values.sum())
        assertEquals(listOf(3334L, 3333L, 3333L), s.values.toList())
    }

    @Test fun splitDedupesMembers() {
        assertEquals(mapOf("a" to 500L, "b" to 500L), SplitEquallyUseCase()(1000, listOf("a", "b", "a")))
    }

    @Test fun splitSmallAmountAcrossMany() {
        val s = SplitEquallyUseCase()(2, listOf("a", "b", "c"))
        assertEquals(2L, s.values.sum())
        assertTrue(s.values.all { it >= 0 })
    }

    @Test fun settlementsClearEveryBalance() {
        val members = listOf(m("a", 6666), m("b", -3333), m("c", -3333))
        val transfers = SuggestSettlementsUseCase()(members)
        assertEquals(2, transfers.size)
        val net = mutableMapOf<String, Long>()
        for (t in transfers) { net[t.fromId] = (net[t.fromId] ?: 0) + t.amountCents; net[t.toId] = (net[t.toId] ?: 0) - t.amountCents }
        // Paying the transfers cancels each balance: debtors pay in, creditors receive.
        members.forEach { assertEquals(-it.balanceCents, net[it.id] ?: 0L, it.id) }
    }

    @Test fun noTransfersWhenSettled() {
        assertTrue(SuggestSettlementsUseCase()(listOf(m("a", 0), m("b", 0))).isEmpty())
    }

    @Test fun transfersAreAtMostMembersMinusOne() {
        val members = listOf(m("a", 500), m("b", 300), m("c", -400), m("d", -250), m("e", -150))
        assertTrue(SuggestSettlementsUseCase()(members).size <= members.size - 1)
    }
}
