package com.billsplitter.app.feature.receipt.domain

import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * What the studio should render. null = the current solo bill (Summary). A group screen sets its own data before opening the studio (Figma R8).
 * Root singleton, in memory only.
 */
class ReceiptSource {
    val override = MutableStateFlow<ReceiptData?>(null)
    val caption = MutableStateFlow("")
}
