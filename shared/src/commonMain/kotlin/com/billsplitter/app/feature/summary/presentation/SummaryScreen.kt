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
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.Banner
import com.billsplitter.app.core.ui.BannerKind
import com.billsplitter.app.core.ui.BreakdownCard
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.PersonRow
import com.billsplitter.app.core.ui.TotalCard
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SummaryScreen(
    onNavigateBack: () -> Unit,
    onNewBill: () -> Unit,
    onNavigateToReceiptStudio: () -> Unit,
    viewModel: SummaryViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            SummaryUiEffect.Navigation.NavigateBack -> onNavigateBack()
            SummaryUiEffect.Navigation.ToNewBill -> onNewBill()
            SummaryUiEffect.Navigation.ToReceiptStudio -> onNavigateToReceiptStudio()
        }
    }

    SummaryContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun SummaryContent(uiState: SummaryUiState, snackbar: SnackbarHostState, onIntent: (SummaryIntent) -> Unit) {
    val cur = currencyLabel(uiState.currency)
    val caption = buildString {
        if (uiState.serviceRate > 0) append("شامل الخدمة ${uiState.serviceRate.toInputText()}%")
        if (uiState.vatRate > 0) append(if (isEmpty()) "شامل " else " و").append("الضريبة ${uiState.vatRate.toInputText()}%")
    }.ifEmpty { null }
    StepScaffold(
        snackbar = snackbar,
        title = "الملخص",
        onBack = { onIntent(SummaryIntent.BackClicked) },
        bottomLabel = "تم",
        onBottomClick = { onIntent(SummaryIntent.NewBillClicked) },
    ) {
        TotalCard("إجمالي الحساب", "${uiState.totals.total.format2()} $cur", caption)
        val rows = buildList {
            add("المجموع الفرعي" to uiState.totals.net.format2())
            if (uiState.totals.discount > 0) add("الخصم" to "-${uiState.totals.discount.format2()}")
            if (uiState.serviceRate > 0) add("الخدمة ${uiState.serviceRate.toInputText()}%" to uiState.totals.service.format2())
            if (uiState.vatRate > 0) add("الضريبة ${uiState.vatRate.toInputText()}%" to uiState.totals.vat.format2())
            if (uiState.totals.delivery > 0) add("التوصيل" to uiState.totals.delivery.format2())
            if (uiState.totals.tip > 0) add("البقشيش" to uiState.totals.tip.format2())
            if (uiState.totals.deposit > 0) add("العربون" to "-${uiState.totals.deposit.format2()}")
        }
        BreakdownCard(rows, "الإجمالي", uiState.totals.total.format2())
        if (uiState.shares.isNotEmpty()) com.billsplitter.app.core.ui.SoftButton("🧾 شارك الفاتورة", { onIntent(SummaryIntent.ShareReceiptClicked) }, Modifier.fillMaxWidth())
        if (uiState.unassignedCount > 0) {
            Banner(BannerKind.Warning, "في ${uiState.unassignedCount} أصناف مش متوزّعة. ارجع وراجع التوزيع.")
        }
        if (uiState.shares.isEmpty()) {
            EmptyState(AppIcon.Users, "مفيش أشخاص", "ضيف أشخاص ووزّع الأصناف.")
        } else {
            Text("حساب كل واحد", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                uiState.shares.forEach { share ->
                    val expanded = share.person.id in uiState.expandedIds
                    PersonRow(
                        avatar = share.person.emoji, colorIndex = share.person.colorIndex, name = share.person.name,
                        caption = "${share.lines.size} أصناف", trailing = "${share.total.format2()} $cur",
                        onClick = { onIntent(SummaryIntent.ToggleExpanded(share.person.id)) },
                    )
                    if (expanded) {
                        val personRows = buildList {
                            share.lines.forEach { l -> add((l.name + if (l.splitCount > 1) " ÷${l.splitCount}" else "") to l.share.format2()) }
                            if (share.discount > 0) add("الخصم" to "-${share.discount.format2()}")
                            if (uiState.serviceRate > 0) add("الخدمة ${uiState.serviceRate.toInputText()}%" to share.service.format2())
                            if (uiState.vatRate > 0) add("الضريبة ${uiState.vatRate.toInputText()}%" to share.vat.format2())
                            if (share.delivery > 0) add("التوصيل" to share.delivery.format2())
                            if (share.tip > 0) add("البقشيش" to share.tip.format2())
                            if (share.deposit > 0) add("العربون" to "-${share.deposit.format2()}")
                        }
                        BreakdownCard(personRows, "الإجمالي", share.total.format2())
                    }
                }
            }
        }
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
