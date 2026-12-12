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
