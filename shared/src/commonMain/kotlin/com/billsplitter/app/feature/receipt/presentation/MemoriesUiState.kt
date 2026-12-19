/**
 * MemoriesUiState
 *
 * Memories state: list (locked ones carry no data), Pro flag, open tile, delete confirm, year recap.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMemory

data class MemoriesUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val memories: List<ReceiptMemory> = emptyList(),
    val isPro: Boolean = false,
    val loaded: Boolean = false,
    val confirmDeleteId: String? = null,
    val openId: String? = null,
    /** Device-only background photo of the open memory, if it was saved with one on this phone. */
    val openPhoto: ByteArray? = null,
) : BaseUiState {
    val lockedCount: Int get() = memories.count { it.locked }
    /** Year recap (Figma R11): how many receipts were saved in the most recent year. */
    val recapYear: String? get() = memories.firstOrNull { !it.locked }?.year
    val recapCount: Int get() = memories.count { !it.locked && it.year == recapYear }
}
