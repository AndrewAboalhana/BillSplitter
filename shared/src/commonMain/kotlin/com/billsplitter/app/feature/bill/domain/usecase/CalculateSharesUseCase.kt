/**
 * CalculateSharesUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Adjustment
import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillTotals
import com.billsplitter.app.feature.bill.domain.model.PersonShare
import com.billsplitter.app.feature.bill.domain.model.ShareLine

/**
 * Same formulas as the PWA when no extra adjustment is on:
 *   share = price / people-on-item
 *   service = subtotal * svc%
 *   vat = (subtotal + service) * vat%
 * Optional adjustments (all default off, so old bills are unchanged):
 *   discount  -> taken off the items first (service and VAT are then charged on the discounted amount)
 *   delivery  -> fixed, split equally between the people, not taxed
 *   tip       -> % of the discounted subtotal, or fixed (split by each person's subtotal)
 *   deposit   -> already paid; subtracted, split by each person's subtotal. A total never goes below 0.
 */
class CalculateSharesUseCase {
    operator fun invoke(bill: Bill): List<PersonShare> {
        val subs = bill.people.map { person ->
            bill.items.mapNotNull { item ->
                if (bill.isPerUnit(item)) {
                    // Each unit is split only among the people on that unit.
                    var share = 0.0; var units = 0; var maxSplit = 1
                    for (k in 0 until item.qty) {
                        val ids = bill.unitPeople(item, k)
                        if (person.id in ids) { share += item.unitPrice / ids.size; units++; maxSplit = maxOf(maxSplit, ids.size) }
                    }
                    if (units > 0) ShareLine(item.name, share, maxSplit, units) else null
                } else {
                    val ids = bill.assignments[item.id].orEmpty()
                    if (person.id in ids) ShareLine(item.name, item.price / ids.size, ids.size) else null
                }
            }
        }
        val subtotals = subs.map { lines -> lines.sumOf { it.share } }
        val sumSub = subtotals.sum()
        val n = bill.people.size
        fun weight(i: Int) = if (sumSub > 0.0) subtotals[i] / sumSub else if (n > 0) 1.0 / n else 0.0
        val fixedDiscount = if (bill.discount.on && !bill.discount.percent) minOf(bill.discount.value.coerceAtLeast(0.0), sumSub) else 0.0

        return bill.people.mapIndexed { i, person ->
            val sub = subtotals[i]
            val discount = when {
                !bill.discount.on -> 0.0
                bill.discount.percent -> sub * bill.discount.value.coerceIn(0.0, 100.0) / 100.0
                else -> fixedDiscount * weight(i)
            }
            val base = sub - discount
            val svc = base * bill.effectiveServiceRate / 100.0
            val vat = (base + svc) * bill.effectiveVatRate / 100.0
            val delivery = if (bill.delivery.on && n > 0) bill.delivery.value.coerceAtLeast(0.0) / n else 0.0
            val tip = tipOf(bill.tip, base, bill.tip.value.coerceAtLeast(0.0) * weight(i))
            val deposit = if (bill.deposit.on) bill.deposit.value.coerceAtLeast(0.0) * weight(i) else 0.0
            val total = (base + svc + vat + delivery + tip - deposit).coerceAtLeast(0.0)
            PersonShare(person, subs[i], sub, svc, vat, total, discount, delivery, tip, deposit)
        }
    }

    fun totals(bill: Bill): BillTotals {
        val net = bill.items.sumOf { it.price }
        val discount = when {
            !bill.discount.on -> 0.0
            bill.discount.percent -> net * bill.discount.value.coerceIn(0.0, 100.0) / 100.0
            else -> minOf(bill.discount.value.coerceAtLeast(0.0), net)
        }
        val base = net - discount
        val svc = base * bill.effectiveServiceRate / 100.0
        val vat = (base + svc) * bill.effectiveVatRate / 100.0
        val delivery = if (bill.delivery.on) bill.delivery.value.coerceAtLeast(0.0) else 0.0
        val tip = tipOf(bill.tip, base, bill.tip.value.coerceAtLeast(0.0))
        val deposit = if (bill.deposit.on) bill.deposit.value.coerceAtLeast(0.0) else 0.0
        val total = (base + svc + vat + delivery + tip - deposit).coerceAtLeast(0.0)
        return BillTotals(net, svc, vat, total, discount, delivery, tip, deposit)
    }

    private fun tipOf(tip: Adjustment, base: Double, fixedShare: Double): Double = when {
        !tip.on -> 0.0
        tip.percent -> base * tip.value.coerceIn(0.0, 100.0) / 100.0
        else -> fixedShare
    }
}
