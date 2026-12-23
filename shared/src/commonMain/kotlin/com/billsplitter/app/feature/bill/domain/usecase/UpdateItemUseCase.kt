/**
 * UpdateItemUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.core.ui.toDoubleOrZero
import com.billsplitter.app.feature.bill.domain.model.BillItem
import kotlin.math.roundToLong
import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class UpdateItemUseCase(private val repository: BillRepository) {
    operator fun invoke(id: String, name: String? = null, price: Double? = null, qty: Int? = null) = repository.update { bill ->
        val q = qty?.coerceIn(1, 99)
        bill.copy(
            items = bill.items.map { if (it.id == id) it.copy(name = name ?: it.name, price = price ?: it.price, qty = q ?: it.qty) else it },
            // Fewer units → drop the assignments of units that no longer exist (back to whole line if only 1 is left).
            // The people of the unit that stays carry over to the whole line, so fixing a wrong quantity never loses them.
            assignments = if (q == null) bill.assignments else {
                val kept = bill.assignments.filterKeys { key -> !key.startsWith("$id#") || (q > 1 && (key.substringAfter('#').toIntOrNull() ?: 0) < q) }
                val lastUnit = bill.assignments["$id#0"]
                if (q == 1 && lastUnit != null) kept + (id to lastUnit) else kept
            },
        )
    }
}

/** Unit price as the item editor shows it ("90", "33.33"). */
fun BillItem.unitPriceText(): String = if (unitPrice % 1.0 == 0.0) unitPrice.toLong().toString() else unitPrice.format2()

/**
 * Line total for what is typed in the item editor. An untouched unit price keeps its exact value (100 / 3 shows as 33.33
 * but must stay 100), so renaming an item never moves money.
 */
fun editedLinePrice(item: BillItem?, unitPriceText: String, qty: Int): Double {
    val unit = if (item != null && unitPriceText.trim() == item.unitPriceText()) item.unitPrice else unitPriceText.toDoubleOrZero()
    if (item != null && qty == item.qty && unit == item.unitPrice) return item.price
    return (unit * qty * 100).roundToLong() / 100.0
}
