package com.billsplitter.app.feature.groups.domain

import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory hand-off between the group "new expense" form and the receipt scanner. */
class GroupScanSession {
    /** True while the scanner was opened from a group expense (so "next" returns to the form). */
    val active = MutableStateFlow(false)
    /** Scanned total (service + VAT included) as input text, consumed once by the form. */
    val scannedAmount = MutableStateFlow<String?>(null)
}
