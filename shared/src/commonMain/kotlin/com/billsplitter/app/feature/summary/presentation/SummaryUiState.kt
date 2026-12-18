/**
 * SummaryUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.summary.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.bill.domain.model.BillTotals
import com.billsplitter.app.feature.bill.domain.model.PersonShare

data class SummaryUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val shares: List<PersonShare> = emptyList(),
    val totals: BillTotals = BillTotals(0.0, 0.0, 0.0, 0.0),
    val serviceRate: Double = 0.0,
    val vatRate: Double = 0.0,
    val currency: String = "",
    val unassignedCount: Int = 0,
    val expandedIds: Set<String> = emptySet(),
) : BaseUiState
