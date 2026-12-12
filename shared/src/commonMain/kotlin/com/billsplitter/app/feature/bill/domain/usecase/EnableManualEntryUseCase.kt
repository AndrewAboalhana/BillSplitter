/**
 * EnableManualEntryUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.repository.BillRepository

/** Skip scanning: show the items step so the user can type items by hand. */
class EnableManualEntryUseCase(private val repository: BillRepository) {
    operator fun invoke() = repository.update { it.copy(manualEntry = true) }
}
