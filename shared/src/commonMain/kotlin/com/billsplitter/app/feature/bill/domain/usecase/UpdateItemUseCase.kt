/**
 * UpdateItemUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class UpdateItemUseCase(private val repository: BillRepository) {
    operator fun invoke(id: String, name: String? = null, price: Double? = null) = repository.update { bill ->
        bill.copy(items = bill.items.map {
            if (it.id == id) it.copy(name = name ?: it.name, price = price ?: it.price) else it
        })
    }
}
