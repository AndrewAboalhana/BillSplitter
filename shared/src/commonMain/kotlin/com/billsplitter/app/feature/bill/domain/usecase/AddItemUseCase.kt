/**
 * AddItemUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class AddItemUseCase(private val repository: BillRepository) {
    operator fun invoke(name: String = "", price: Double = 0.0, qty: Int = 1) = repository.update { bill ->
        val nextId = "i" + ((bill.items.mapNotNull { it.id.drop(1).toIntOrNull() }.maxOrNull() ?: -1) + 1)
        bill.copy(items = bill.items + BillItem(nextId, name.trim(), price, qty.coerceIn(1, 99)))
    }
}
