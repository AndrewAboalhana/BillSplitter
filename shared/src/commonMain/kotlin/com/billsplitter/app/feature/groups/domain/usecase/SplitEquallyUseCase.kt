/**
 * SplitEquallyUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

/** Splits an amount in integer cents; the leftover cents go one each to the first members, so shares always sum exactly. */
class SplitEquallyUseCase {
    operator fun invoke(amountCents: Long, memberIds: List<String>): Map<String, Long> {
        require(memberIds.isNotEmpty()) { "no members" }
        val ids = memberIds.distinct()
        val base = amountCents / ids.size
        val extra = (amountCents % ids.size).toInt()
        return ids.mapIndexed { i, id -> id to base + if (i < extra) 1 else 0 }.toMap()
    }
}
