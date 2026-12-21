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
import com.billsplitter.app.core.ui.currencyLabel
import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.core.ui.formatDateTime
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val observeHistory: ObserveHistoryUseCase,
    private val clearHistory: ClearHistoryUseCase,
    private val receiptSource: com.billsplitter.app.feature.receipt.domain.ReceiptSource,
    private val deleteEntry: com.billsplitter.app.feature.history.domain.usecase.DeleteHistoryEntryUseCase,
) : BaseViewModel<HistoryIntent, HistoryUiState, HistoryUiEffect>(HistoryUiState()) {

    private var lastDeleted: com.billsplitter.app.feature.history.domain.model.HistoryEntry? = null

    init {
        viewModelScope.launch { observeHistory().collect { list -> setState { copy(entries = list) } } }
    }

    override fun onIntent(intent: HistoryIntent) {
        when (intent) {
            is HistoryIntent.ToggleExpanded -> setState { copy(expandedId = if (expandedId == intent.id) null else intent.id) }
            is HistoryIntent.ShareClicked -> {
                // An old bill becomes a receipt in the studio: free = default theme, Pro = themes and styles (gated there).
                val e = uiState.value.entries.firstOrNull { it.id == intent.id } ?: return
                receiptSource.override.value = com.billsplitter.app.feature.receipt.domain.model.ReceiptData(
                    lines = e.people.map { com.billsplitter.app.feature.receipt.domain.model.ReceiptLine(it.name, it.total.format2()) },
                    title = e.merchant.trim(),
                    meta = tr("${e.people.size} أشخاص · ${e.itemCount} أصناف", "${e.people.size} people · ${e.itemCount} items"),
                    number = com.billsplitter.app.feature.receipt.domain.model.receiptNumber(e.createdAtMs),
                    total = e.total.format2(),
                    currency = currencyLabel(e.currency),
                )
                receiptSource.caption.value = formatDateTime(e.createdAtMs)
                sendEffect(HistoryUiEffect.ToReceiptStudio)
            }
            HistoryIntent.ClearClicked -> setState { copy(confirmClear = true) }
            HistoryIntent.ClearConfirmed -> { clearHistory(); setState { copy(confirmClear = false, expandedId = null) }; sendEffect(HistoryUiEffect.ShowMessage(tr("اتمسح السجل", "History cleared"))) }
            is HistoryIntent.DeleteSwiped -> {
                val e = uiState.value.entries.firstOrNull { it.id == intent.id } ?: return
                lastDeleted = e
                deleteEntry(e.id)
                setState { copy(expandedId = if (expandedId == e.id) null else expandedId) }
                sendEffect(HistoryUiEffect.ShowUndo(tr("اتمسحت الفاتورة", "Bill deleted"), tr("تراجع", "Undo")))
            }
            HistoryIntent.UndoDelete -> lastDeleted?.let { deleteEntry.undo(it); lastDeleted = null }
            HistoryIntent.DialogDismissed -> setState { copy(confirmClear = false) }
            is HistoryIntent.FilterChanged -> setState { copy(filter = intent.filter, expandedId = null) }
        }
    }
}
