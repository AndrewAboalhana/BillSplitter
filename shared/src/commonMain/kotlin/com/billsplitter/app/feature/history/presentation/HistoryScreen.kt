/**
 * HistoryScreen
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import com.billsplitter.app.core.ui.AppColors
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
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
fun HistoryScreen(viewModel: HistoryViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    CollectEffects(viewModel.effect) { effect ->
        when (effect) { is HistoryUiEffect.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) } }
    }
    HistoryContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun HistoryContent(uiState: HistoryUiState, snackbar: SnackbarHostState, onIntent: (HistoryIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, title = tr("السجل", "History"), subtitle = if (uiState.entries.isEmpty()) null else tr("فواتيرك اللي قسّمتها", "Bills you've split"), tab = AppTab.History) {
        if (uiState.entries.isEmpty()) {
            EmptyState(AppIcon.Receipt, tr("لسه مفيش فواتير", "No bills yet"), tr("الفاتورة بتظهر هنا لما تدوس \"تم\" في الملخص.", "A bill shows up here when you tap \"Done\" in the summary."))
        } else {
            com.billsplitter.app.core.ui.SplitCard(gap = 0.dp) {
                uiState.entries.forEachIndexed { i, e ->
                    if (i > 0) com.billsplitter.app.core.ui.RowDivider()
                    val cur = currencyLabel(e.currency)
                    com.billsplitter.app.core.ui.ListRow(
                        title = formatDateTime(e.createdAtMs),
                        caption = tr("${e.people.size} أشخاص · ${e.itemCount} أصناف", "${e.people.size} people · ${e.itemCount} items"),
                        leading = { com.billsplitter.app.core.ui.IconTile(com.billsplitter.app.core.ui.AppIcon.Receipt, if (i % 2 == 0) AppColors.Mint else AppColors.Peach, if (i % 2 == 0) AppColors.OnMint else AppColors.OnPeach, size = 42.dp, iconSize = 20.dp) },
                        trailing = "${e.total.format2()} $cur",
                        onClick = { onIntent(HistoryIntent.ToggleExpanded(e.id)) },
                    )
                    if (uiState.expandedId == e.id) {
                        Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            e.people.forEach { p -> com.billsplitter.app.core.ui.BreakdownRow(p.name, p.total.format2()) }
                        }
                    }
                }
            }
            Text(
                tr("امسح السجل", "Clear history"), style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Red),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable { onIntent(HistoryIntent.ClearClicked) }.padding(vertical = 8.dp),
            )
        }
    }
    if (uiState.confirmClear) {
        ConfirmDialog(tr("تمسح السجل؟", "Clear history?"), tr("الفواتير المحفوظة على الجهاز هتتمسح ومينفعش ترجع.", "Bills saved on this device will be deleted and can't be recovered."), tr("امسح", "Delete"), { onIntent(HistoryIntent.ClearConfirmed) }, { onIntent(HistoryIntent.DialogDismissed) }, danger = true)
    }
}

@Preview
@Composable
private fun HistoryPreview() {
    val e = HistoryEntry(1, 1_764_900_000_000, tr("ج.م", "EGP"), 491.6, 3, listOf(HistoryPerson(tr("أحمد", "Ahmed"), 318.1), HistoryPerson(tr("سارة", "Sara"), 173.5)))
    AppTheme { HistoryContent(HistoryUiState(entries = listOf(e), expandedId = 1), remember { SnackbarHostState() }) {} }
}
