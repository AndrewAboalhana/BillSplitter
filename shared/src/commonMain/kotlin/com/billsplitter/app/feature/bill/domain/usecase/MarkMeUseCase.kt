/**
 * MarkMeUseCase — "ده أنا" in People: marks one person as the user (only one at a time; tapping again clears it).
 * The flag is saved with the bill in History and drives the "فيها أنا" filter — no name matching.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class MarkMeUseCase(private val repository: BillRepository) {
    operator fun invoke(personId: String) = repository.update { bill ->
        val alreadyMe = bill.people.firstOrNull { it.id == personId }?.isMe == true
        bill.copy(people = bill.people.map { it.copy(isMe = !alreadyMe && it.id == personId) })
    }
}
