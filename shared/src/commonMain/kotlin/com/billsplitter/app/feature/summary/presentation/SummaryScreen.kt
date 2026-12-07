package com.billsplitter.app.feature.summary.presentation

import com.billsplitter.app.core.i18n.tr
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
        if (uiState.serviceRate > 0) append(tr("شامل الخدمة ${uiState.serviceRate.toInputText()}%", "Incl. service ${uiState.serviceRate.toInputText()}%"))
        if (uiState.vatRate > 0) append(if (isEmpty()) tr("شامل ", "Incl. ") else tr(" و", " and ")).append(tr("الضريبة ${uiState.vatRate.toInputText()}%", "VAT ${uiState.vatRate.toInputText()}%"))
    }.ifEmpty { null }
    StepScaffold(
        snackbar = snackbar,
        title = tr("الملخص", "Summary"),
        onBack = { onIntent(SummaryIntent.BackClicked) },
        bottomLabel = tr("تم", "Done"),
        onBottomClick = { onIntent(SummaryIntent.NewBillClicked) },
    ) {
        TotalCard(tr("إجمالي الحساب", "Bill total"), "${uiState.totals.total.format2()} $cur", caption)
        val rows = buildList {
            add(tr("المجموع الفرعي", "Subtotal") to uiState.totals.net.format2())
            if (uiState.totals.discount > 0) add(tr("الخصم", "Discount") to "-${uiState.totals.discount.format2()}")
            if (uiState.serviceRate > 0) add(tr("الخدمة ${uiState.serviceRate.toInputText()}%", "Service ${uiState.serviceRate.toInputText()}%") to uiState.totals.service.format2())
            if (uiState.vatRate > 0) add(tr("الضريبة ${uiState.vatRate.toInputText()}%", "VAT ${uiState.vatRate.toInputText()}%") to uiState.totals.vat.format2())
            if (uiState.totals.delivery > 0) add(tr("التوصيل", "Delivery") to uiState.totals.delivery.format2())
            if (uiState.totals.tip > 0) add(tr("البقشيش", "Tip") to uiState.totals.tip.format2())
            if (uiState.totals.deposit > 0) add(tr("العربون", "Deposit") to "-${uiState.totals.deposit.format2()}")
        }
        BreakdownCard(rows, tr("الإجمالي", "Total"), uiState.totals.total.format2())
        if (uiState.shares.isNotEmpty()) com.billsplitter.app.core.ui.SoftButton(tr("🧾 شارك الفاتورة", "🧾 Share receipt"), { onIntent(SummaryIntent.ShareReceiptClicked) }, Modifier.fillMaxWidth())
        if (uiState.unassignedCount > 0) {
            Banner(BannerKind.Warning, tr("في ${uiState.unassignedCount} أصناف مش متوزّعة. ارجع وراجع التوزيع.", "${uiState.unassignedCount} items aren't assigned. Go back and check the split."))
        }
        if (uiState.shares.isEmpty()) {
            EmptyState(AppIcon.Users, tr("مفيش أشخاص", "No people"), tr("ضيف أشخاص ووزّع الأصناف.", "Add people and assign the items."))
        } else {
            Text(tr("حساب كل واحد", "Each person's share"), style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                uiState.shares.forEach { share ->
                    val expanded = share.person.id in uiState.expandedIds
                    PersonRow(
                        avatar = share.person.emoji, colorIndex = share.person.colorIndex, name = share.person.name,
                        caption = tr("${share.lines.size} أصناف", "${share.lines.size} items"), trailing = "${share.total.format2()} $cur",
                        onClick = { onIntent(SummaryIntent.ToggleExpanded(share.person.id)) },
                    )
                    if (expanded) {
                        val personRows = buildList {
                            share.lines.forEach { l -> add((l.name + if (l.splitCount > 1) " ÷${l.splitCount}" else "") to l.share.format2()) }
                            if (share.discount > 0) add(tr("الخصم", "Discount") to "-${share.discount.format2()}")
                            if (uiState.serviceRate > 0) add(tr("الخدمة ${uiState.serviceRate.toInputText()}%", "Service ${uiState.serviceRate.toInputText()}%") to share.service.format2())
                            if (uiState.vatRate > 0) add(tr("الضريبة ${uiState.vatRate.toInputText()}%", "VAT ${uiState.vatRate.toInputText()}%") to share.vat.format2())
                            if (share.delivery > 0) add(tr("التوصيل", "Delivery") to share.delivery.format2())
                            if (share.tip > 0) add(tr("البقشيش", "Tip") to share.tip.format2())
                            if (share.deposit > 0) add(tr("العربون", "Deposit") to "-${share.deposit.format2()}")
                        }
                        BreakdownCard(personRows, tr("الإجمالي", "Total"), share.total.format2())
                    }
                }
            }
        }
    }
}

private val ahmed = Person("p0", tr("أحمد", "Ahmed"), "😊", 0)
private val previewState = SummaryUiState(
    shares = listOf(
        PersonShare(ahmed, listOf(ShareLine(tr("برجر كلاسيك", "Classic burger"), 92.5, 2), ShareLine(tr("بيتزا مارجريتا", "Margherita pizza"), 160.0, 1)), 252.5, 30.3, 35.3, 318.1),
        PersonShare(Person("p1", tr("سارة", "Sara"), "😎", 1), listOf(ShareLine(tr("برجر كلاسيك", "Classic burger"), 92.5, 2)), 92.5, 11.1, 14.5, 118.1),
        PersonShare(Person("p2", tr("كريم", "Karim"), "🤩", 2), listOf(ShareLine(tr("عصير برتقال", "Orange juice"), 45.0, 1)), 45.0, 5.4, 7.0, 57.4),
    ),
    totals = BillTotals(385.0, 46.8, 60.4, 491.6),
    serviceRate = 12.0,
    vatRate = 14.0,
    currency = tr("ج.م", "EGP"),
    expandedIds = setOf("p0"),
)

@Preview
@Composable
private fun SummaryPreview() {
    AppTheme { SummaryContent(previewState, remember { SnackbarHostState() }) {} }
}
