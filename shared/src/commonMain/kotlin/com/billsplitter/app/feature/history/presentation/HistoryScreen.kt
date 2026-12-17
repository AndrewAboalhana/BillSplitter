/**
 * HistoryScreen — "السجل" tab (canvas "Split — New Identity" › History).
 *
 * - Title "السجل" + "الفواتير اللي قسمتها".
 * - Filter chips: "الكل" / "الشهر ده" / "فيها أنا" (lime when selected). "فيها أنا" = bills where you tapped
 *   "ده أنا" on a person in the People step.
 * - Expanded bill: per-person totals + "شارك / خصّص الفاتورة" → Receipt Studio.
 * - One white card of bills: tinted receipt tile (mint / peach / blue / grey), shop name from the scan (or "فاتورة الساعة hh:mm"),
 *   "N أشخاص · N أصناف · النهارده/امبارح/date", total. Tap → per-person breakdown.
 * - Forest month card: "قسمت N فواتير الشهر ده بإجمالي X ج.م".
 * - Coral "امسح السجل" → confirm dialog. Bills live on this device only. Tab bar from [StepScaffold].
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.presentation

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import com.billsplitter.app.core.ui.sameMonth
import com.billsplitter.app.core.ui.dayLabel
import com.billsplitter.app.core.ui.nowMs
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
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
fun HistoryScreen(onNavigateToReceiptStudio: () -> Unit, viewModel: HistoryViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            is HistoryUiEffect.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            HistoryUiEffect.ToReceiptStudio -> onNavigateToReceiptStudio()
            is HistoryUiEffect.ShowUndo -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                if (snackbar.showSnackbar(effect.message, actionLabel = effect.action, duration = androidx.compose.material3.SnackbarDuration.Short) == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                    viewModel.onIntent(HistoryIntent.UndoDelete)
                }
            }
        }
    }
    HistoryContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun HistoryContent(uiState: HistoryUiState, snackbar: SnackbarHostState, onIntent: (HistoryIntent) -> Unit) {
    val now = nowMs()
    val monthEntries = uiState.entries.filter { sameMonth(it.createdAtMs, now) }
    val shown = when (uiState.filter) {
        HistoryFilter.All -> uiState.entries
        HistoryFilter.ThisMonth -> monthEntries
        HistoryFilter.Mine -> uiState.entries.filter { it.includesMe }
    }
    StepScaffold(snackbar = snackbar, title = tr("السجل", "History"), subtitle = tr("الفواتير اللي قسمتها", "Bills you've split"), tab = AppTab.History) {
        if (uiState.entries.isEmpty()) {
            EmptyState(AppIcon.Receipt, tr("لسه مفيش فواتير", "No bills yet"), tr("الفاتورة بتظهر هنا لما تدوس \"تمام\" في الملخص.", "A bill shows up here when you tap \"Done\" in the summary."))
        } else {
            // 1. Filter chips (lime = selected, grey = idle).
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(tr("الكل", "All"), uiState.filter == HistoryFilter.All) { onIntent(HistoryIntent.FilterChanged(HistoryFilter.All)) }
                FilterChip(tr("الشهر ده", "This month"), uiState.filter == HistoryFilter.ThisMonth) { onIntent(HistoryIntent.FilterChanged(HistoryFilter.ThisMonth)) }
                FilterChip(tr("فيها أنا", "With me"), uiState.filter == HistoryFilter.Mine) { onIntent(HistoryIntent.FilterChanged(HistoryFilter.Mine)) }
            }
            // 2. Bills card.
            if (shown.isEmpty()) {
                Text(if (uiState.filter == HistoryFilter.Mine) tr("مفيش فواتير فيها انت — دوس «ده أنا» جنب اسمك في الأشخاص", "No bills with you — tap «That's me» next to your name in People") else tr("مفيش فواتير الشهر ده", "No bills this month"), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2))
            } else com.billsplitter.app.core.ui.SplitCard(gap = 0.dp) {
                shown.forEachIndexed { i, e ->
                    if (i > 0) com.billsplitter.app.core.ui.RowDivider()
                    val (bg, fg) = tint(i)
                    // Swipe either way to delete this bill (snackbar offers Undo).
                    SwipeToDelete(key = e.id, onDelete = { onIntent(HistoryIntent.DeleteSwiped(e.id)) }) {
                    com.billsplitter.app.core.ui.ListRow(
                        title = e.merchant.ifBlank { formatDateTime(e.createdAtMs + 2 * 3_600_000L).takeLast(5).let { tr("فاتورة الساعة $it", "Bill at $it") } },
                        caption = tr("${e.people.size} أشخاص · ${e.itemCount} أصناف · ", "${e.people.size} people · ${e.itemCount} items · ") + dayLabel(e.createdAtMs, now),
                        // Canvas: round avatar with the shop's first letter; receipt icon when the name is unknown.
                        leading = {
                            if (e.merchant.isNotBlank()) androidx.compose.foundation.layout.Box(
                                Modifier.size(42.dp).clip(androidx.compose.foundation.shape.CircleShape).background(bg), contentAlignment = Alignment.Center,
                            ) { Text(e.merchant.trim().take(1), style = MaterialTheme.typography.titleMedium.copy(color = fg)) }
                            else com.billsplitter.app.core.ui.IconTile(AppIcon.Receipt, bg, fg, size = 42.dp, iconSize = 20.dp)
                        },
                        trailing = e.total.format2(),
                        onClick = { onIntent(HistoryIntent.ToggleExpanded(e.id)) },
                    )
                    }
                    if (uiState.expandedId == e.id) {
                        Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            e.people.forEach { p -> com.billsplitter.app.core.ui.BreakdownRow(p.name, "${p.total.format2()} ${currencyLabel(e.currency)}") }
                            // Old bill → Receipt Studio (free: default theme; Pro: themes and styles).
                            com.billsplitter.app.core.ui.TextLink(tr("شارك / خصّص الفاتورة", "Share / customize receipt"), { onIntent(HistoryIntent.ShareClicked(e.id)) })
                        }
                    }
                }
            }
            // 3. Forest month summary.
            if (monthEntries.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(AppColors.Hero).padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    com.billsplitter.app.core.ui.AppIconView(AppIcon.Calc, size = 20.dp, tint = AppColors.Action)
                    val sum = monthEntries.sumOf { it.total }
                    Text(
                        tr("قسمت ${monthEntries.size} فواتير الشهر ده بإجمالي ${sum.format2()} ج.م", "You split ${monthEntries.size} bills this month, ${sum.format2()} in total"),
                        style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero, lineHeight = 21.sp), modifier = Modifier.weight(1f),
                    )
                }
            }
            // 4. Clear (coral text).
            Text(
                tr("امسح السجل", "Clear history"), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.OnPeach, fontSize = 13.sp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable { onIntent(HistoryIntent.ClearClicked) }.padding(vertical = 8.dp),
            )
        }
    }
    if (uiState.confirmClear) {
        ConfirmDialog(tr("تمسح السجل؟", "Clear history?"), tr("الفواتير المحفوظة على الجهاز هتتمسح ومينفعش ترجع.", "Bills saved on this device will be deleted and can't be recovered."), tr("امسح", "Delete"), { onIntent(HistoryIntent.ClearConfirmed) }, { onIntent(HistoryIntent.DialogDismissed) }, danger = true)
    }
}

private fun tint(i: Int) = when (i % 4) {
    0 -> AppColors.Mint to AppColors.OnMint
    1 -> AppColors.Peach to AppColors.OnPeach
    2 -> Color(0xFFE6ECF7) to Color(0xFF2B4C7E)
    else -> AppColors.Border.copy(alpha = 0.5f) to AppColors.Text2
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelSmall.copy(color = if (selected) AppColors.OnAction else AppColors.Text2, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(if (selected) AppColors.Action else AppColors.Border.copy(alpha = 0.5f))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

@Preview
@Composable
private fun HistoryPreview() {
    val e = HistoryEntry(1, 1_764_900_000_000, tr("ج.م", "EGP"), 491.6, 3, listOf(HistoryPerson(tr("أحمد", "Ahmed"), 318.1), HistoryPerson(tr("سارة", "Sara"), 173.5)))
    AppTheme { HistoryContent(HistoryUiState(entries = listOf(e), expandedId = 1), remember { SnackbarHostState() }) {} }
}

/** Swipe a row away (either direction) → red strip with a trash icon underneath → [onDelete]. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDelete(key: Any, onDelete: () -> Unit, content: @Composable () -> Unit) {
    val state = androidx.compose.material3.rememberSwipeToDismissBoxState()
    androidx.compose.runtime.LaunchedEffect(state.currentValue) {
        if (state.currentValue != androidx.compose.material3.SwipeToDismissBoxValue.Settled) { onDelete(); state.snapTo(androidx.compose.material3.SwipeToDismissBoxValue.Settled) }
    }
    androidx.compose.runtime.key(key) {
        androidx.compose.material3.SwipeToDismissBox(
            state = state,
            backgroundContent = {
                Row(
                    Modifier.fillMaxWidth().fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(AppColors.Red.copy(alpha = 0.14f)).padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (state.dismissDirection == androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd) Arrangement.Start else Arrangement.End,
                ) { com.billsplitter.app.core.ui.AppIconView(AppIcon.Trash, size = 20.dp, tint = AppColors.Red) }
            },
        ) { androidx.compose.foundation.layout.Box(Modifier.background(AppColors.Card)) { content() } }
    }
}
