/**
 * HomeUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.home.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.history.domain.model.HistoryEntry

data class HomeUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val recent: List<HistoryEntry> = emptyList(),
) : BaseUiState
