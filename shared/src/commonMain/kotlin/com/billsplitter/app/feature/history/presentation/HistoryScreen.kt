package com.billsplitter.app.feature.history.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppTab
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.BreakdownCard
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.PersonRow
import com.billsplitter.app.core.ui.SoftButton
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.currencyLabel
import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.core.ui.formatDateTime
import com.billsplitter.app.feature.history.domain.model.HistoryEntry
import com.billsplitter.app.feature.history.domain.model.HistoryPerson
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/** "السجل" tab: bills finished with "تم", newest first, stored on this device only. */
@Composable
fun HistoryScreen(onNavigateToReceiptStudio: () -> Unit, viewModel: HistoryViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            is HistoryUiEffect.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            HistoryUiEffect.ToReceiptStudio -> onNavigateToReceiptStudio()
        }
    }
    HistoryContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun HistoryContent(uiState: HistoryUiState, snackbar: SnackbarHostState, onIntent: (HistoryIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, title = "السجل", subtitle = if (uiState.entries.isEmpty()) null else "فواتيرك اللي قسّمتها", tab = AppTab.History) {
        if (uiState.entries.isEmpty()) {
            EmptyState(AppIcon.Receipt, "لسه مفيش فواتير", "الفاتورة بتظهر هنا لما تدوس \"تم\" في الملخص.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                uiState.entries.forEach { e ->
                    val cur = currencyLabel(e.currency)
                    PersonRow(
                        avatar = "🧾", colorIndex = 0, name = formatDateTime(e.createdAtMs),
                        caption = "${e.people.size} أشخاص · ${e.itemCount} أصناف", trailing = "${e.total.format2()} $cur",
                        onClick = { onIntent(HistoryIntent.ToggleExpanded(e.id)) },
                    )
                    if (uiState.expandedId == e.id) {
                        BreakdownCard(e.people.map { it.name to it.total.format2() }, "الإجمالي", e.total.format2())
                        SoftButton("🧾 شارك / خصّص الفاتورة", { onIntent(HistoryIntent.ShareClicked(e.id)) }, Modifier.fillMaxWidth())
                    }
                }
            }
            SoftButton("مسح السجل", { onIntent(HistoryIntent.ClearClicked) }, Modifier.fillMaxWidth())
        }
    }
    if (uiState.confirmClear) {
        ConfirmDialog("تمسح السجل؟", "الفواتير المحفوظة على الجهاز هتتمسح ومينفعش ترجع.", "امسح", { onIntent(HistoryIntent.ClearConfirmed) }, { onIntent(HistoryIntent.DialogDismissed) }, danger = true)
    }
}

@Preview
@Composable
private fun HistoryPreview() {
    val e = HistoryEntry(1, 1_764_900_000_000, "ج.م", 491.6, 3, listOf(HistoryPerson("أحمد", 318.1), HistoryPerson("سارة", 173.5)))
    AppTheme { HistoryContent(HistoryUiState(entries = listOf(e), expandedId = 1), remember { SnackbarHostState() }) {} }
}
