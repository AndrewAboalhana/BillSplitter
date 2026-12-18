/**
 * HistoryUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.history.domain.model.HistoryEntry

data class HistoryUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val entries: List<HistoryEntry> = emptyList(),
    val expandedId: Long? = null,
    val confirmClear: Boolean = false,
    /** "الشهر ده" chip selected. */
    val filter: HistoryFilter = HistoryFilter.All,
) : BaseUiState

/** History chips: الكل / الشهر ده / فيها أنا. */
enum class HistoryFilter { All, ThisMonth, Mine }
