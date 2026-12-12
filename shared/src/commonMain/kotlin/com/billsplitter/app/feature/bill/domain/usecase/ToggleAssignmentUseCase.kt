/**
 * ToggleAssignmentUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class ToggleAssignmentUseCase(private val repository: BillRepository) {
    operator fun invoke(itemId: String, personId: String) = repository.update { bill ->
        val cur = bill.assignments[itemId].orEmpty()
        val next = if (personId in cur) cur - personId else cur + personId
        bill.copy(assignments = bill.assignments + (itemId to next))
    }
}
