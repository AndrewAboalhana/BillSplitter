/**
 * ScanUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.bill.domain.model.AdjustmentKind
import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.model.BillTotals

enum class ScanPhase { Upload, Scanning, Items }

data class ScanUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val items: List<BillItem> = emptyList(),
    val bill: Bill = Bill(),
    val totals: BillTotals = BillTotals(0.0, 0.0, 0.0, 0.0),
    val editing: AdjustmentKind? = null,
    val showConsentDialog: Boolean = false,
    val manualEntry: Boolean = false,
    val currency: String = "",
) : BaseUiState {
    val phase: ScanPhase
        get() = when {
            isLoading -> ScanPhase.Scanning
            items.isNotEmpty() || manualEntry -> ScanPhase.Items
            else -> ScanPhase.Upload
        }
}
