package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillTotals
import com.billsplitter.app.feature.bill.domain.model.PersonShare
import com.billsplitter.app.feature.bill.domain.model.ShareLine

/**
 * Same formulas as the PWA:
 *   share = price / people-on-item
 *   service = subtotal * svc%
 *   vat = (subtotal + service) * vat%
 */
class CalculateSharesUseCase {
    operator fun invoke(bill: Bill): List<PersonShare> = bill.people.map { person ->
        val lines = bill.items.mapNotNull { item ->
            val ids = bill.assignments[item.id].orEmpty()
            if (person.id in ids) ShareLine(item.name, item.price / ids.size, ids.size) else null
        }
        val sub = lines.sumOf { it.share }
        val svc = sub * bill.serviceRate / 100.0
        val vat = (sub + svc) * bill.vatRate / 100.0
        PersonShare(person, lines, sub, svc, vat, sub + svc + vat)
    }

    fun totals(bill: Bill): BillTotals {
        val net = bill.items.sumOf { it.price }
        val svc = net * bill.serviceRate / 100.0
        val vat = (net + svc) * bill.vatRate / 100.0
        return BillTotals(net, svc, vat, net + svc + vat)
    }
}
