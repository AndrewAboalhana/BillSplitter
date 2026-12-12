/**
 * BillRepositoryImpl
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.data

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.repository.BillRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class BillRepositoryImpl : BillRepository {
    private val _bill = MutableStateFlow(Bill())
    override val bill: StateFlow<Bill> = _bill.asStateFlow()
    override fun update(transform: (Bill) -> Bill) = _bill.update(transform)
    override fun reset() { _bill.value = Bill() }
}
