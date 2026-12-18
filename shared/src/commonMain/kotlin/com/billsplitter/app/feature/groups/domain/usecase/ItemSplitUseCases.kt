/**
 * ItemSplitUseCases
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.groups.domain.ItemSplit
import com.billsplitter.app.feature.groups.domain.SplitPerson
import kotlin.math.roundToLong

private val emojis = listOf("😊", "😎", "🤩", "🥳", "😄", "🤗", "😉", "🙂")

/** Turns group members into the people of the bill (member id = person id) so the normal item assignment screen can be reused. */
class MembersToBillPeopleUseCase {
    operator fun invoke(members: List<SplitPerson>): List<Person> =
        members.mapIndexed { i, m -> Person(m.id, m.name, emojis[i % emojis.size], i % 8) }
}

/**
 * Per-member amounts for a group expense from an item-assigned bill: each member pays only for the items assigned to them,
 * plus their part of service, VAT, delivery and tip (same formulas as the solo flow). Members with nothing get no split row.
 * The expense total is the sum of the member amounts, so the splits always add up exactly.
 */
class BuildItemSplitUseCase(private val calculateShares: CalculateSharesUseCase) {
    operator fun invoke(bill: Bill): ItemSplit {
        val splits = calculateShares(bill)
            .associate { it.person.id to (it.total * 100.0).roundToLong() }
            .filterValues { it > 0L }
        return ItemSplit(splits.values.sum(), splits)
    }
}
