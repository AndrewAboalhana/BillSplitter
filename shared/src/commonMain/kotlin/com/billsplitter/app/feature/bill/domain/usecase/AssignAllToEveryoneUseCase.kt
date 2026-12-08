/**
 * AssignAllToEveryoneUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.repository.BillRepository

/** "Split everything equally between everyone". */
class AssignAllToEveryoneUseCase(private val repository: BillRepository) {
    operator fun invoke() = repository.update { bill ->
        val all = bill.people.map { it.id }.toSet()
        bill.copy(assignments = bill.items.associate { it.id to all })
    }
}
