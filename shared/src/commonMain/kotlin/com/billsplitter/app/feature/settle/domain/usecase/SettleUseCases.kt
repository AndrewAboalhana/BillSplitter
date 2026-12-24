/**
 * SettleUseCases — thin use cases over [SettleRepository], plus the rule that turns balances into person rows.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settle.domain.usecase

import com.billsplitter.app.feature.groups.domain.usecase.SuggestSettlementsUseCase
import com.billsplitter.app.feature.settle.domain.model.SettleGroup
import com.billsplitter.app.feature.settle.domain.model.SettleKind
import com.billsplitter.app.feature.settle.domain.model.SettleLine
import com.billsplitter.app.feature.settle.domain.repository.SettleRepository

/**
 * My rows in one group. Net per group (fewest transfers, same rule as the group's own "Settle up"), so inside a group I
 * either pay or get paid. Waiting claims count as paid when working out what is left, and are listed on their own.
 */
class BuildSettleLinesUseCase(private val suggest: SuggestSettlementsUseCase) {
    operator fun invoke(g: SettleGroup): List<SettleLine> {
        val me = g.members.firstOrNull { it.isMe } ?: return emptyList()
        val byId = g.members.associateBy { it.id }
        val waiting = g.claims.mapNotNull { c ->
            val from = byId[c.fromId] ?: return@mapNotNull null
            val to = byId[c.toId] ?: return@mapNotNull null
            when {
                to.isMe || (to.isGhost && g.iOwn) -> SettleLine(g.id, g.name, g.currency, from, c.amountCents, SettleKind.Answer, c)
                from.isMe -> SettleLine(g.id, g.name, g.currency, to, c.amountCents, SettleKind.PayWaiting, c)
                else -> null
            }
        }
        val left = g.members.map { m ->
            m.copy(balanceCents = m.balanceCents + g.claims.filter { it.fromId == m.id }.sumOf { it.amountCents } - g.claims.filter { it.toId == m.id }.sumOf { it.amountCents })
        }
        val open = suggest(left).mapNotNull { t ->
            when (me.id) {
                t.fromId -> byId[t.toId]?.let { SettleLine(g.id, g.name, g.currency, it, t.amountCents, SettleKind.Pay) }
                t.toId -> byId[t.fromId]?.let { SettleLine(g.id, g.name, g.currency, it, t.amountCents, SettleKind.Owed, remindedToday = it.id in g.remindedIds) }
                else -> null
            }
        }
        // My answer first, then what I can do now, then what waits for someone else.
        return waiting.filter { it.kind == SettleKind.Answer } + open + waiting.filter { it.kind == SettleKind.PayWaiting }
    }
}

class GetSettleOverviewUseCase(private val repository: SettleRepository) {
    suspend operator fun invoke(): Result<List<SettleGroup>> = repository.overview()
}

class ClaimPaymentUseCase(private val repository: SettleRepository) {
    suspend operator fun invoke(line: SettleLine) = repository.claimPayment(line.groupId, line.person.id, line.amountCents)
}

class RespondClaimUseCase(private val repository: SettleRepository) {
    suspend operator fun invoke(claimId: String, received: Boolean) = repository.respond(claimId, received)
}

class CancelClaimUseCase(private val repository: SettleRepository) {
    suspend operator fun invoke(claimId: String) = repository.cancel(claimId)
}

class NudgeClaimUseCase(private val repository: SettleRepository) {
    suspend operator fun invoke(claimId: String) = repository.nudge(claimId)
}

class MarkReceivedUseCase(private val repository: SettleRepository) {
    suspend operator fun invoke(line: SettleLine) = repository.markReceived(line.groupId, line.person.id, line.amountCents)
}
