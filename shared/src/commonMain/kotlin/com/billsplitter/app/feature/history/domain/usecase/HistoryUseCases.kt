/**
 * HistoryUseCases
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.history.domain.HistoryRepository
import com.billsplitter.app.feature.history.domain.model.HistoryEntry
import com.billsplitter.app.feature.history.domain.model.HistoryPerson
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class ObserveHistoryUseCase(private val repository: HistoryRepository) {
    operator fun invoke() = repository.entries
}

class ClearHistoryUseCase(private val repository: HistoryRepository) {
    operator fun invoke() = repository.clear()
}

/** Saves a finished bill. Does nothing for an empty bill (no items or nobody to split with). */
class SaveBillToHistoryUseCase(
    private val repository: HistoryRepository,
    private val calculateShares: CalculateSharesUseCase,
) {
    @OptIn(ExperimentalTime::class)
    /** [myName] = signed-in display name; a person with the same name marks the bill as "فيها أنا". */
    operator fun invoke(bill: Bill, myName: String? = null) {
        val shares = calculateShares(bill)
        if (bill.items.isEmpty() || shares.isEmpty()) return
        val now = Clock.System.now().toEpochMilliseconds()
        repository.add(
            HistoryEntry(
                id = now,
                createdAtMs = now,
                currency = bill.currency,
                total = calculateShares.totals(bill).total,
                itemCount = bill.items.size,
                people = shares.map { HistoryPerson(it.person.name, it.total) },
                merchant = bill.merchant,
                includesMe = myName != null && bill.people.any { it.name.trim().equals(myName.trim(), ignoreCase = true) },
            ),
        )
    }
}
