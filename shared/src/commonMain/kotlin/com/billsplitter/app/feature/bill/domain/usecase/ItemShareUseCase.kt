/**
 * ItemShareUseCase — one person's part of one receipt line, before service, VAT and other adjustments.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillItem

/** Same split rule as [CalculateSharesUseCase] (whole line shared, or unit by unit). */
class ItemShareUseCase {
    operator fun invoke(bill: Bill, item: BillItem, personId: String): Double =
        if (bill.isPerUnit(item)) {
            (0 until item.qty).sumOf { k -> bill.unitPeople(item, k).let { ids -> if (personId in ids) item.unitPrice / ids.size else 0.0 } }
        } else {
            bill.assignments[item.id].orEmpty().let { ids -> if (personId in ids) item.price / ids.size else 0.0 }
        }
}
