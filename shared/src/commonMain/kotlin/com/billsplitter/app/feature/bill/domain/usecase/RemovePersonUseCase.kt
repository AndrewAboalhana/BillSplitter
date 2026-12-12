/**
 * RemovePersonUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class RemovePersonUseCase(private val repository: BillRepository) {
    operator fun invoke(id: String) = repository.update { bill ->
        bill.copy(
            people = bill.people.filterNot { it.id == id },
            assignments = bill.assignments.mapValues { (_, ids) -> ids - id },
        )
    }
}
