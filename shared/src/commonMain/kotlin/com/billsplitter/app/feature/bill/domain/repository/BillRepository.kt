/**
 * BillRepository
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.repository

import com.billsplitter.app.feature.bill.domain.model.Bill
import kotlinx.coroutines.flow.StateFlow

/** Single in-memory source of truth for the current bill. Shared by all steps. */
interface BillRepository {
    val bill: StateFlow<Bill>
    fun update(transform: (Bill) -> Bill)
    fun reset()
}
