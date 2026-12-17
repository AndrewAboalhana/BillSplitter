/**
 * SummaryScreen — "نصيب كل واحد" (canvas "Split — New Identity" › Summary).
 *
 * - Top bar: back circle + title.
 * - Forest hero: "إجمالي الفاتورة", big total, then lines: المجموع, خدمة x٪, ضريبة x٪, توصيل/بقشيش, and lime
 *   "− " lines for خصم / عربون.
 * - Warning strip (yellow) when items are still unassigned.
 * - People card: initial avatar (lime / mint / peach / blue), name, "صنف واحد" / "N أصناف", bold share.
 *   Tapping a row expands that person's breakdown (items ÷ sharers, service, VAT, extras).
 * - Bottom: ghost "شارك الفاتورة" (opens Receipt Studio: themed image/text share) beside lime "تمام" (saves to history, new bill).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.summary.presentation

import androidx.compose.foundation.layout.size
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.HeroLine
import com.billsplitter.app.core.ui.InfoStrip
import com.billsplitter.app.core.ui.StripKind
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.ListRow
import com.billsplitter.app.core.ui.BreakdownRow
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
    val share = org.koin.compose.koinInject<com.billsplitter.app.core.platform.PlatformShare>()

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            SummaryUiEffect.Navigation.NavigateBack -> onNavigateBack()
            SummaryUiEffect.Navigation.ToNewBill -> onNewBill()
            is SummaryUiEffect.Ui.ShareText -> share.shareText(effect.text)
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
        title = tr("نصيب كل واحد", "Each person's share"),
        topBack = { onIntent(SummaryIntent.BackClicked) },
        bottomLabel = tr("تمام", "Done"),
        onBottomClick = { onIntent(SummaryIntent.NewBillClicked) },
        onBack = { onIntent(SummaryIntent.ShareReceiptClicked) },
        secondaryLabel = tr("شارك الفاتورة", "Share the bill"),
        secondaryBeside = true,
    ) {
        com.billsplitter.app.core.ui.HeroCard {
            Text(tr("إجمالي الفاتورة", "Bill total"), style = MaterialTheme.typography.bodySmall.copy(color = com.billsplitter.app.core.ui.AppColors.OnHero.copy(alpha = 0.8f)))
            Text("${uiState.totals.total.format2()} $cur", style = MaterialTheme.typography.headlineLarge.copy(color = com.billsplitter.app.core.ui.AppColors.OnHero))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HeroLine(tr("المجموع", "Subtotal"), uiState.totals.net.format2())
                if (uiState.serviceRate > 0) HeroLine(tr("خدمة ${uiState.serviceRate.toInputText()}٪", "Service ${uiState.serviceRate.toInputText()}%"), uiState.totals.service.format2())
                if (uiState.vatRate > 0) HeroLine(tr("ضريبة ${uiState.vatRate.toInputText()}٪", "VAT ${uiState.vatRate.toInputText()}%"), uiState.totals.vat.format2())
                if (uiState.totals.delivery > 0) HeroLine(tr("التوصيل", "Delivery"), uiState.totals.delivery.format2())
                if (uiState.totals.tip > 0) HeroLine(tr("البقشيش", "Tip"), uiState.totals.tip.format2())
                if (uiState.totals.discount > 0) HeroLine(tr("خصم", "Discount"), "− ${uiState.totals.discount.format2()}", highlight = true)
                if (uiState.totals.deposit > 0) HeroLine(tr("العربون", "Deposit"), "− ${uiState.totals.deposit.format2()}", highlight = true)
            }
        }
        if (uiState.unassignedCount > 0) {
            InfoStrip(
                if (uiState.unassignedCount == 1) tr("صنف واحد لسه مش متوزّع — ارجع راجع التقسيم.", "One item isn't assigned yet — go back and check the split.")
                else tr("${uiState.unassignedCount} أصناف لسه مش متوزّعة — ارجع راجع التقسيم.", "${uiState.unassignedCount} items aren't assigned yet — go back and check the split."),
                StripKind.Warning, icon = AppIcon.Warning,
            )
        }
        if (uiState.shares.isEmpty()) {
            EmptyState(AppIcon.Users, tr("مفيش أشخاص", "No people"), tr("ضيف أشخاص ووزّع الأصناف.", "Add people and assign the items."))
        } else {
            SplitCard(gap = 0.dp) {
                uiState.shares.forEachIndexed { i, share ->
                    if (i > 0) RowDivider()
                    val expanded = share.person.id in uiState.expandedIds
                    ListRow(
                        title = share.person.name,
                        caption = if (share.lines.size == 1) tr("صنف واحد", "1 item") else tr("${share.lines.size} أصناف", "${share.lines.size} items"),
                        leading = { InitialAvatar(share.person.name, i) },
                        trailing = "${share.total.format2()} $cur",
                        onClick = { onIntent(SummaryIntent.ToggleExpanded(share.person.id)) },
                    )
                    if (expanded) {
                        Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            share.lines.forEach { l -> BreakdownRow(l.name + when { l.units > 0 -> " ×${l.units}"; l.splitCount > 1 -> " ÷${l.splitCount}"; else -> "" }, l.share.format2()) }
                            if (share.discount > 0) BreakdownRow(tr("الخصم", "Discount"), "-${share.discount.format2()}")
                            if (uiState.serviceRate > 0) BreakdownRow(tr("الخدمة ${uiState.serviceRate.toInputText()}%", "Service ${uiState.serviceRate.toInputText()}%"), share.service.format2())
                            if (uiState.vatRate > 0) BreakdownRow(tr("الضريبة ${uiState.vatRate.toInputText()}%", "VAT ${uiState.vatRate.toInputText()}%"), share.vat.format2())
                            if (share.delivery > 0) BreakdownRow(tr("التوصيل", "Delivery"), share.delivery.format2())
                            if (share.tip > 0) BreakdownRow(tr("البقشيش", "Tip"), share.tip.format2())
                            if (share.deposit > 0) BreakdownRow(tr("العربون", "Deposit"), "-${share.deposit.format2()}")
                        }
                    }
                }
            }
        }
    }
}

/** 42dp initial avatar; tint cycles lime / mint / peach / blue like the canvas. */
@Composable
private fun InitialAvatar(name: String, index: Int) {
    val (bg, fg) = when (index % 4) {
        0 -> com.billsplitter.app.core.ui.AppColors.Action to com.billsplitter.app.core.ui.AppColors.OnAction
        1 -> com.billsplitter.app.core.ui.AppColors.Mint to com.billsplitter.app.core.ui.AppColors.OnMint
        2 -> com.billsplitter.app.core.ui.AppColors.Peach to com.billsplitter.app.core.ui.AppColors.OnPeach
        else -> androidx.compose.ui.graphics.Color(0xFFE6ECF7) to androidx.compose.ui.graphics.Color(0xFF2B4C7E)
    }
    androidx.compose.foundation.layout.Box(
        Modifier.size(42.dp).clip(androidx.compose.foundation.shape.CircleShape).background(bg),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) { Text(name.trim().take(1), style = MaterialTheme.typography.titleMedium.copy(color = fg)) }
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
