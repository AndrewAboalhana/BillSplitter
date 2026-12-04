package com.billsplitter.app.feature.scan.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.bill.domain.model.BillItem

enum class ScanPhase { Upload, Scanning, Items }

data class ScanUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val items: List<BillItem> = emptyList(),
    val serviceRateText: String = "",
    val vatRateText: String = "",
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
