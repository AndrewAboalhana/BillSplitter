/**
 * ResetBillUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class ResetBillUseCase(private val repository: BillRepository) {
    operator fun invoke() = repository.reset()
}

/** Puts a kept bill back as the current one (group expense: "edit the split"). */
class RestoreBillUseCase(private val repository: BillRepository) {
    operator fun invoke(bill: com.billsplitter.app.feature.bill.domain.model.Bill) = repository.update { bill }
}
