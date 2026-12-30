/**
 * HistoryUseCases
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ItemShareUseCase
import com.billsplitter.app.feature.history.domain.HistoryRepository
import com.billsplitter.app.feature.history.domain.model.HistoryEntry
import com.billsplitter.app.feature.history.domain.model.HistoryItem
import com.billsplitter.app.feature.history.domain.model.HistoryPerson
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class ObserveHistoryUseCase(private val repository: HistoryRepository) {
    operator fun invoke() = repository.entries
}

/** Swipe-to-delete one bill; [undo] puts it back. */
class DeleteHistoryEntryUseCase(private val repository: HistoryRepository) {
    operator fun invoke(id: Long) = repository.remove(id)
    fun undo(entry: com.billsplitter.app.feature.history.domain.model.HistoryEntry) = repository.restore(entry)
}

class ClearHistoryUseCase(private val repository: HistoryRepository) {
    operator fun invoke() = repository.clear()
}

/** Saves a finished bill. Does nothing for an empty bill (no items or nobody to split with). */
class SaveBillToHistoryUseCase(
    private val repository: HistoryRepository,
    private val calculateShares: CalculateSharesUseCase,
    private val itemShare: ItemShareUseCase = ItemShareUseCase(),
) {
    @OptIn(ExperimentalTime::class)
    operator fun invoke(bill: Bill) {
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
                people = shares.map { HistoryPerson(it.person.name, it.total, it.service, it.vat, it.person.isMe) },
                merchant = bill.merchant,
                includesMe = bill.people.any { it.isMe },
                items = bill.items.filter { it.price > 0.0 }.map { item ->
                    HistoryItem(item.name.trim().take(80), item.price, item.qty, shares.map { itemShare(bill, item, it.person.id) })
                },
            ),
        )
    }
}
