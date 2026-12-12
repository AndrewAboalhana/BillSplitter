/**
 * ObserveBillUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.repository.BillRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveBillUseCase(private val repository: BillRepository) {
    operator fun invoke(): StateFlow<Bill> = repository.bill
}
