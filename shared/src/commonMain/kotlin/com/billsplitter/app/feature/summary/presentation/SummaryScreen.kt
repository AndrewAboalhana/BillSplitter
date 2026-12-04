package com.billsplitter.app.feature.summary.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.Avatar
import com.billsplitter.app.core.ui.GoldPanel
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.currencyLabel
import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.core.ui.toInputText
import com.billsplitter.app.feature.bill.domain.model.BillTotals
import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.bill.domain.model.PersonShare
import com.billsplitter.app.feature.bill.domain.model.ShareLine
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SummaryScreen(
    onNavigateBack: () -> Unit,
    onNewBill: () -> Unit,
    viewModel: SummaryViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            SummaryUiEffect.Navigation.NavigateBack -> onNavigateBack()
            SummaryUiEffect.Navigation.ToNewBill -> onNewBill()
        }
    }

    SummaryContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun SummaryContent(uiState: SummaryUiState, snackbar: SnackbarHostState, onIntent: (SummaryIntent) -> Unit) {
    val cur = currencyLabel(uiState.currency)
    StepScaffold(
        snackbar = snackbar,
        step = 3,
        onBack = { onIntent(SummaryIntent.BackClicked) },
        bottomLabel = "✓ تم!",
        onBottomClick = { onIntent(SummaryIntent.NewBillClicked) },
    ) {
        GrandCard(uiState, cur)
        if (uiState.unassignedCount > 0) {
            Text(
                "⚠️ في ${uiState.unassignedCount} أصناف مش متعينة — ارجع خطوة وعيّنها",
                style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Red),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(AppColors.Red.copy(alpha = 0.05f))
                    .border(BorderStroke(1.dp, AppColors.Red.copy(alpha = 0.2f)), RoundedCornerShape(11.dp)).padding(12.dp),
            )
        }
        if (uiState.shares.isEmpty()) {
            AppCard {
                Text("💰", fontSize = 42.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("لا يوجد أشخاص", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
                Text("أضف أشخاص وعيّن الأصناف", style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            uiState.shares.forEach { share ->
                SumCard(share, expanded = share.person.id in uiState.expandedIds, uiState = uiState, cur = cur, onIntent = onIntent)
            }
        }
    }
}

/** Figma "GrandCard" (web .grand-card). */
@Composable
private fun GrandCard(uiState: SummaryUiState, cur: String) {
    GoldPanel(radius = 18, strong = true) {
        Column(Modifier.fillMaxWidth().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("إجمالي الفاتورة", style = MaterialTheme.typography.labelSmall.copy(color = AppColors.Gold, letterSpacing = 1.5.sp))
            Text(uiState.totals.total.format2(), style = MaterialTheme.typography.headlineLarge.copy(color = AppColors.Gold))
            Text(cur, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Gold))
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Breakdown("صافي", uiState.totals.net)
                if (uiState.totals.service > 0) Breakdown("خدمة", uiState.totals.service)
                if (uiState.totals.vat > 0) Breakdown("ضريبة", uiState.totals.vat)
            }
        }
    }
}

@Composable
private fun Breakdown(label: String, value: Double) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value.format2(), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = AppColors.Text))
    }
}

/** Figma "SumCard" (web .sum-card): tap to expand the breakdown. */
@Composable
private fun SumCard(share: PersonShare, expanded: Boolean, uiState: SummaryUiState, cur: String, onIntent: (SummaryIntent) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(AppColors.Card).border(BorderStroke(1.5.dp, AppColors.Border), shape)) {
        Row(
            Modifier.fillMaxWidth().clickable { onIntent(SummaryIntent.ToggleExpanded(share.person.id)) }.padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Avatar(share.person.emoji, share.person.colorIndex)
            Column(Modifier.weight(1f)) {
                Text(share.person.name, style = MaterialTheme.typography.titleMedium)
                Text("${share.lines.size} أصناف • اضغط للتفاصيل", style = MaterialTheme.typography.labelMedium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(share.total.format2(), style = MaterialTheme.typography.headlineSmall.copy(color = AppColors.Gold))
                Text(cur, style = MaterialTheme.typography.labelMedium)
            }
            Text(if (expanded) "▴" else "▾", style = MaterialTheme.typography.bodySmall)
        }
        if (expanded) {
            Column(
                Modifier.fillMaxWidth().drawBehind { drawLine(AppColors.Border, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
                    .padding(start = 15.dp, end = 15.dp, top = 5.dp, bottom = 13.dp),
            ) {
                if (share.lines.isEmpty()) Text("لا توجد أصناف", style = MaterialTheme.typography.bodySmall)
                share.lines.forEach { l -> BreakdownRow(l.name + if (l.splitCount > 1) " ÷${l.splitCount}" else "", l.share.format2()) }
                if (uiState.serviceRate > 0) BreakdownRow("خدمة ${uiState.serviceRate.toInputText()}%", "+${share.service.format2()}")
                if (uiState.vatRate > 0) BreakdownRow("ضريبة ${uiState.vatRate.toInputText()}%", "+${share.vat.format2()}")
                val dash = AppColors.Border
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp)
                        .drawBehind { drawLine(dash, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))) }
                        .padding(top = 9.dp),
                ) {
                    Text("المجموع", style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold), modifier = Modifier.weight(1f))
                    Text("${share.total.format2()} $cur", style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold))
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp), modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, color = AppColors.Text, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
    }
}

private val ahmed = Person("p0", "أحمد", "😊", 0)
private val previewState = SummaryUiState(
    shares = listOf(
        PersonShare(ahmed, listOf(ShareLine("برجر كلاسيك", 92.5, 2), ShareLine("بيتزا مارجريتا", 160.0, 1)), 252.5, 30.3, 35.3, 318.1),
        PersonShare(Person("p1", "سارة", "😎", 1), listOf(ShareLine("برجر كلاسيك", 92.5, 2)), 92.5, 11.1, 14.5, 118.1),
        PersonShare(Person("p2", "كريم", "🤩", 2), listOf(ShareLine("عصير برتقال", 45.0, 1)), 45.0, 5.4, 7.0, 57.4),
    ),
    totals = BillTotals(385.0, 46.8, 60.4, 491.6),
    serviceRate = 12.0,
    vatRate = 14.0,
    currency = "ج.م",
    expandedIds = setOf("p0"),
)

@Preview
@Composable
private fun SummaryPreview() {
    AppTheme { SummaryContent(previewState, remember { SnackbarHostState() }) {} }
}
