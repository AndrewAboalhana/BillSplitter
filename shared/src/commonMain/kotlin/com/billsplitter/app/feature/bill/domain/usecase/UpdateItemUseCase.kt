/**
 * UpdateItemUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class UpdateItemUseCase(private val repository: BillRepository) {
    operator fun invoke(id: String, name: String? = null, price: Double? = null, qty: Int? = null) = repository.update { bill ->
        val q = qty?.coerceIn(1, 99)
        bill.copy(
            items = bill.items.map { if (it.id == id) it.copy(name = name ?: it.name, price = price ?: it.price, qty = q ?: it.qty) else it },
            // Fewer units → drop the assignments of units that no longer exist (back to whole line if only 1 is left).
            assignments = if (q == null) bill.assignments else bill.assignments.filterKeys { key ->
                !key.startsWith("$id#") || (q > 1 && (key.substringAfter('#').toIntOrNull() ?: 0) < q)
            },
        )
    }
}
