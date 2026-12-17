/**
 * RemoveItemUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class RemoveItemUseCase(private val repository: BillRepository) {
    operator fun invoke(id: String) = repository.update { bill ->
        bill.copy(items = bill.items.filterNot { it.id == id }, assignments = bill.assignments.filterKeys { it != id && !it.startsWith("$id#") })
    }
}
