/**
 * ItemSplitUseCases
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ItemShareUseCase
import com.billsplitter.app.feature.groups.domain.ExpensePart
import com.billsplitter.app.feature.groups.domain.ExpensePartKind
import com.billsplitter.app.feature.groups.domain.ItemSplit
import com.billsplitter.app.feature.groups.domain.SplitPerson
import kotlin.math.roundToLong

private val emojis = listOf("😊", "😎", "🤩", "🥳", "😄", "🤗", "😉", "🙂")

/** Turns group members into the people of the bill (member id = person id) so the normal item assignment screen can be reused. */
class MembersToBillPeopleUseCase {
    operator fun invoke(members: List<SplitPerson>): List<Person> =
        members.mapIndexed { i, m -> Person(m.id, m.name, emojis[i % emojis.size], i % 8, isMe = m.isMe, avatarUrl = m.avatarUrl) }
}

/**
 * Puts [bill] on screen for this group again without losing work: the current members become the people, and choices are
 * kept for everyone who is still a member.
 */
class PrepareItemDraftUseCase(private val membersToPeople: MembersToBillPeopleUseCase) {
    operator fun invoke(bill: Bill, members: List<SplitPerson>): Bill {
        val ids = members.map { it.id }.toSet()
        return bill.copy(people = membersToPeople(members), assignments = bill.assignments.mapValues { (_, who) -> who intersect ids })
    }
}

/** "Burger, Pizza" per member id: what each amount on the form is made of. */
class ItemNamesByMemberUseCase {
    operator fun invoke(bill: Bill): Map<String, List<String>> =
        bill.people.associate { p -> p.id to bill.items.filter { p.id in bill.peopleOn(it) }.map { it.name } }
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

/**
 * What each member's amount in [BuildItemSplitUseCase]'s result is made of: their items, service, VAT and everything else
 * (discount, delivery, tip, deposit) as one line. Rounding goes to the biggest item, so each member adds up to the cent.
 */
class BuildExpensePartsUseCase(private val calculateShares: CalculateSharesUseCase, private val itemShare: ItemShareUseCase = ItemShareUseCase()) {
    operator fun invoke(bill: Bill, splits: Map<String, Long>): List<ExpensePart> = calculateShares(bill).flatMap { s ->
        val id = s.person.id
        val total = splits[id] ?: return@flatMap emptyList()
        val items = bill.items.mapNotNull { item ->
            val cents = itemShare(bill, item, id).cents()
            val unit = item.unitPrice.cents()
            if (cents <= 0L || unit <= 0L) null else ExpensePart(id, ExpensePartKind.Item, item.name.trim().take(80), cents.toDouble() / unit, unit, cents)
        }
        val extra = listOf(ExpensePartKind.Service to s.service, ExpensePartKind.Vat to s.vat, ExpensePartKind.Other to s.delivery + s.tip - s.discount - s.deposit)
            .mapNotNull { (kind, v) -> v.cents().takeIf { it != 0L }?.let { ExpensePart(id, kind, "", 1.0, 0L, it) } }
        val diff = total - (items + extra).sumOf { it.amountCents }
        val biggest = items.indices.maxByOrNull { items[it].amountCents }
        when {
            diff == 0L -> items + extra
            biggest != null && diff in -5L..5L -> items.mapIndexed { i, p -> if (i == biggest) p.copy(amountCents = p.amountCents + diff) else p } + extra
            else -> items + extra + ExpensePart(id, ExpensePartKind.Other, "", 1.0, 0L, diff)
        }
    }

    private fun Double.cents() = (this * 100.0).roundToLong()
}
