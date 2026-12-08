/**
 * HistoryViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.history.domain.usecase.ClearHistoryUseCase
import com.billsplitter.app.feature.history.domain.usecase.ObserveHistoryUseCase
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val observeHistory: ObserveHistoryUseCase,
    private val clearHistory: ClearHistoryUseCase,
) : BaseViewModel<HistoryIntent, HistoryUiState, HistoryUiEffect>(HistoryUiState()) {

    init {
        viewModelScope.launch { observeHistory().collect { list -> setState { copy(entries = list) } } }
    }

    override fun onIntent(intent: HistoryIntent) {
        when (intent) {
            is HistoryIntent.ToggleExpanded -> setState { copy(expandedId = if (expandedId == intent.id) null else intent.id) }
            HistoryIntent.ClearClicked -> setState { copy(confirmClear = true) }
            HistoryIntent.ClearConfirmed -> { clearHistory(); setState { copy(confirmClear = false, expandedId = null) }; sendEffect(HistoryUiEffect.ShowMessage(tr("اتمسح السجل", "History cleared"))) }
            HistoryIntent.DialogDismissed -> setState { copy(confirmClear = false) }
            is HistoryIntent.FilterChanged -> setState { copy(thisMonthOnly = intent.thisMonth, expandedId = null) }
        }
    }
}
