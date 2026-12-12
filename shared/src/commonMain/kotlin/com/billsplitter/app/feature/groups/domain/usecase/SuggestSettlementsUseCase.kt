/**
 * SuggestSettlementsUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.model.Member
import com.billsplitter.app.feature.groups.domain.model.Transfer
import kotlin.math.min

/** Greedy "who pays whom" with at most (members - 1) transfers: biggest debtor pays biggest creditor first. */
class SuggestSettlementsUseCase {
    operator fun invoke(members: List<Member>): List<Transfer> {
        val creditors = members.filter { it.balanceCents > 0 }.sortedByDescending { it.balanceCents }.map { it.id to it.balanceCents }.toMutableList()
        val debtors = members.filter { it.balanceCents < 0 }.sortedBy { it.balanceCents }.map { it.id to -it.balanceCents }.toMutableList()
        val out = mutableListOf<Transfer>()
        var c = 0
        var d = 0
        while (c < creditors.size && d < debtors.size) {
            val pay = min(creditors[c].second, debtors[d].second)
            out += Transfer(fromId = debtors[d].first, toId = creditors[c].first, amountCents = pay)
            creditors[c] = creditors[c].first to creditors[c].second - pay
            debtors[d] = debtors[d].first to debtors[d].second - pay
            if (creditors[c].second == 0L) c++
            if (debtors[d].second == 0L) d++
        }
        return out
    }
}
