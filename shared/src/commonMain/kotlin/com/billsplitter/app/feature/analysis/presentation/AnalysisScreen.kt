/**
 * AnalysisScreen — «تحليلك»: my real share and pace, why it moved, and (Pro) where it went, what got pricier, service and VAT. A card without enough data isn't shown.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.IconTile
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.LimeTabs
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.MoneyText
import com.billsplitter.app.core.ui.MoreRow
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SoftButton
import com.billsplitter.app.core.ui.SpendCategory
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.groupedCents
import com.billsplitter.app.core.ui.shortDay
import com.billsplitter.app.feature.analysis.domain.model.Analysis
import com.billsplitter.app.feature.analysis.domain.model.AnalysisBill
import com.billsplitter.app.feature.analysis.domain.model.AnalysisPeriod
import com.billsplitter.app.feature.analysis.domain.model.CategorySpend
import com.billsplitter.app.feature.analysis.domain.model.GroupsPart
import com.billsplitter.app.feature.analysis.domain.model.PriceRise
import com.billsplitter.app.feature.analysis.domain.model.SpendReason
import com.billsplitter.app.feature.analysis.domain.model.SpendTrend
import com.billsplitter.app.feature.analysis.domain.model.TaxSpend
import kotlin.math.abs
import kotlin.math.roundToInt
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AnalysisScreen(onNavigateBack: () -> Unit, onNavigateToPro: () -> Unit, viewModel: AnalysisViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.onIntent(AnalysisIntent.Load) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            AnalysisUiEffect.Navigation.NavigateBack -> onNavigateBack()
            AnalysisUiEffect.Navigation.ToPro -> onNavigateToPro()
        }
    }
    AnalysisContent(uiState, viewModel::onIntent)
}

@Composable
internal fun AnalysisContent(uiState: AnalysisUiState, onIntent: (AnalysisIntent) -> Unit) {
    val a = uiState.analysis
    StepScaffold(remember { SnackbarHostState() }, title = tr("تحليلك", "Your insights"), topBack = { onIntent(AnalysisIntent.BackClicked) }) {
        LimeTabs(AnalysisPeriod.entries.map { AnalysisCopy.periodName(it) }, uiState.period.ordinal) { onIntent(AnalysisIntent.PeriodSelected(AnalysisPeriod.entries[it])) }
        when {
            uiState.errorMessage != null -> {
                InlineError(uiState.errorMessage)
                SoftButton(tr("جرّب تاني", "Try again"), { onIntent(AnalysisIntent.Load) }, Modifier.fillMaxWidth())
            }
            a == null -> LoadingBlock()
            a.bills == 0 && a.groups == null -> EmptyState(
                AppIcon.TrendUp, tr("لسه مفيش أرقام", "No numbers yet"),
                tr("قسّم فاتورة وعلّم «ده أنا»، أو ضيف مصروف في جروب، والتحليل هيظهر هنا.", "Split a bill and mark “This is me”, or add a group expense, and your insights show up here."),
            )
            else -> {
                Share(a, uiState.forecastCents)
                a.groups?.let { InGroups(it) }
                val reason = uiState.reason
                if (reason != null) Why(reason, a, uiState.showBills) { onIntent(AnalysisIntent.BillsToggled) }
                else if (a.list.isNotEmpty()) SplitCard { MoreRow(tr("شوف الفواتير (${a.bills})", "See the bills (${a.bills})"), uiState.showBills) { onIntent(AnalysisIntent.BillsToggled) }; if (uiState.showBills) Bills(a.list) }
                if (a.categories.isNotEmpty()) Categories(a.categories)
                a.price?.let { Price(it, uiState.showPrices) { onIntent(AnalysisIntent.PricesToggled) } }
                a.tax?.let { Tax(it) }
                if (a.locked) Locked { onIntent(AnalysisIntent.ProClicked) }
                Text(
                    tr("محسوب من ${a.bills} فاتورة ومصروف بالجنيه. التحليل ده ليك إنت بس.", "Based on ${a.bills} bills and expenses in EGP. Only you can see this."),
                    Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun Share(a: Analysis, forecast: Long?) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(AppColors.Hero).padding(horizontal = 18.dp, vertical = 20.dp)) {
        Text(tr("نصيبك الفعلي لحد النهارده", "Your real share so far"), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.HeroInk2, fontSize = 14.sp))
        MoneyText(a.mineCents, "EGP", size = 42.sp, color = AppColors.OnHero, unitColor = AppColors.HeroInk2, unitSize = 16.sp, whole = true)
        if (forecast != null) Row(Modifier.fillMaxWidth()) {
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    append(AnalysisCopy.paceLine(a.period))
                    pushStyle(androidx.compose.ui.text.SpanStyle(color = AppColors.Action, fontWeight = FontWeight.SemiBold)); append(pounds(forecast)); pop()
                },
                style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.OnHero, fontSize = 14.sp, lineHeight = 24.sp),
            )
        }
        Box(Modifier.height(14.dp))
        AnalysisChart(a, forecast)
    }
}

@Composable
private fun InGroups(g: GroupsPart) {
    val diff = g.paidCents - g.shareCents
    SplitCard(gap = 10.dp) {
        Text(tr("في الجروبات", "In your groups"), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Figure(tr("دفعت", "You paid"), g.paidCents, AppColors.Text, Modifier.weight(1f))
            Figure(tr("نصيبك", "Your share"), g.shareCents, AppColors.Text, Modifier.weight(1f))
            // Not a balance (settle-ups aren't in it), so the words say what it is.
            Figure(if (diff >= 0) tr("دفعت زيادة", "Paid extra") else tr("دفعت أقل بـ", "Paid less by"), abs(diff), if (diff >= 0) AppColors.Green else AppColors.Red, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Figure(label: String, cents: Long, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), maxLines = 1)
        MoneyText(cents, "EGP", size = 18.sp, color = color, whole = true)
    }
}

@Composable
private fun Why(r: SpendReason, a: Analysis, open: Boolean, onToggle: () -> Unit) {
    val up = r.trend in setOf(SpendTrend.MoreTimes, SpendTrend.HigherEach, SpendTrend.BothUp)
    SplitCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(if (up) AppIcon.TrendUp else if (r.trend == SpendTrend.Steady) AppIcon.Check else AppIcon.TrendDown, if (up) AppColors.Peach else AppColors.Mint, if (up) AppColors.OnPeach else AppColors.OnMint, size = 38.dp, iconSize = 19.dp)
            Text(AnalysisCopy.reason(r), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 24.sp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Compare(tr("مرات الصرف", "Times"), r.times.toString(), r.prevTimes.toString(), r.trend == SpendTrend.MoreTimes || r.trend == SpendTrend.BothUp, Modifier.weight(1f))
            Compare(tr("متوسط المرة", "Avg. each time"), r.averageCents.groupedCents(true), r.prevAverageCents.groupedCents(true), r.trend == SpendTrend.HigherEach || r.trend == SpendTrend.BothUp, Modifier.weight(1f))
        }
        Text(AnalysisCopy.comparedWith(a.period), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp))
        MoreRow(tr("شوف الفواتير (${a.bills})", "See the bills (${a.bills})"), open, onToggle)
        if (open) Bills(a.list)
    }
}

@Composable
private fun Compare(label: String, now: String, before: String, highlight: Boolean, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(AppColors.Bg3.copy(alpha = if (AppColors.isDark) 1f else 0.55f)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(now, Modifier.alignByBaseline(), style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (highlight) AppColors.OnPeach else AppColors.Text))
            Text(tr("كان $before", "was $before"), Modifier.alignByBaseline(), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp))
        }
    }
}

@Composable
private fun Bills(list: List<AnalysisBill>) {
    Column {
        list.forEach { b ->
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(b.title.ifBlank { tr("فاتورة", "Bill") }, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(shortDay(b.day) + if (b.inGroup) tr(" · جروب", " · group") else "", style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp))
                }
                MoneyText(b.cents, "EGP", size = 14.sp)
            }
        }
    }
}

/** Biggest three named, everything else in one row, so four colours are always enough. */
internal fun topCategories(all: List<CategorySpend>): List<CategorySpend> {
    val named = all.filter { it.key != SpendCategory.Other.key }.sortedByDescending { it.cents }
    val rest = named.drop(if (named.size == 4 && all.size == 4) 4 else 3).sumOf { it.cents } + all.filter { it.key == SpendCategory.Other.key }.sumOf { it.cents }
    return named.take(if (rest == 0L) 4 else 3) + if (rest > 0L) listOf(CategorySpend(SpendCategory.Other.key, rest)) else emptyList()
}

@Composable
private fun Categories(all: List<CategorySpend>) {
    val rows = topCategories(all)
    val total = rows.sumOf { it.cents }.coerceAtLeast(1L)
    fun color(i: Int, c: CategorySpend) = if (c.key == SpendCategory.Other.key) AppColors.ChartRest else AppColors.Chart[i % AppColors.Chart.size]
    SplitCard(gap = 0.dp) {
        Text(tr("فلوسك راحت فين", "Where your money went"), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp).height(14.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            rows.forEachIndexed { i, c -> Box(Modifier.weight((c.cents.toFloat() / total).coerceAtLeast(0.02f)).height(14.dp).clip(RoundedCornerShape(5.dp)).background(color(i, c))) }
        }
        rows.forEachIndexed { i, c ->
            if (i > 0) RowDivider()
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(4.dp)).background(color(i, c)))
                Text(SpendCategory.of(c.key).label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp))
                Text("${(c.cents * 100.0 / total).roundToInt()}%", Modifier.width(42.dp), style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp))
                Box(Modifier.width(92.dp), contentAlignment = Alignment.CenterEnd) { MoneyText(c.cents, "EGP", size = 16.sp, whole = true) }
            }
        }
    }
}

@Composable
private fun Price(p: PriceRise, open: Boolean, onToggle: () -> Unit) {
    SplitCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(SpendCategory.of(p.category).icon, AppColors.Mint, AppColors.OnMint, size = 38.dp, iconSize = 19.dp)
            Column(Modifier.weight(1f)) {
                Text(tr("السعر زاد: ${p.item}", "Pricier now: ${p.item}"), style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(p.place, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                "\u2066+${p.percent}%\u2069", Modifier.clip(RoundedCornerShape(99.dp)).background(AppColors.Peach).padding(horizontal = 11.dp, vertical = 5.dp),
                style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnPeach, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PriceAt(p.oldDay, p.oldCents, AppColors.Text)
            val dash = AppColors.Border
            Canvas(Modifier.weight(1f).height(2.dp)) { drawLine(dash, Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))) }
            AppIconView(AppIcon.ChevronLeft, size = 18.dp, tint = AppColors.Text2)
            PriceAt(p.newDay, p.newCents, AppColors.OnPeach)
        }
        Text(
            tr("اشتريته ${times(p.times)} في الفترة دي، يعني دفعت ${pounds(p.extraCents)} زيادة.", "You had it ${times(p.times)} in this period, so you paid ${pounds(p.extraCents)} extra."),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 22.sp),
        )
        MoreRow(tr("شوف الأسعار", "See the prices"), open, onToggle)
        if (open) Column {
            p.history.forEach { h ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(shortDay(h.day), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp))
                    MoneyText(h.cents, "EGP", size = 14.sp)
                }
            }
        }
    }
}

private fun times(n: Int) = when (n) { 1 -> tr("مرة", "once"); 2 -> tr("مرتين", "twice"); in 3..10 -> tr("$n مرات", "$n times"); else -> tr("$n مرة", "$n times") }

@Composable
private fun PriceAt(day: String, cents: Long, color: Color) {
    Column {
        Text(shortDay(day), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp))
        MoneyText(cents, "EGP", size = 20.sp, color = color)
    }
}

@Composable
private fun Tax(t: TaxSpend) {
    SplitCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(AppIcon.Receipt, AppColors.Bg3, AppColors.Purple, size = 38.dp, iconSize = 19.dp)
            Column(Modifier.weight(1f)) {
                Text(tr("خدمة وضريبة", "Service and VAT"), style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
                Text(tr("خدمة ${t.serviceCents.groupedCents(true)} + ضريبة ${t.vatCents.groupedCents(true)}", "Service ${t.serviceCents.groupedCents(true)} + VAT ${t.vatCents.groupedCents(true)}"), style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp))
            }
            MoneyText(t.totalCents, "EGP", size = 20.sp, whole = true)
        }
        Text(
            tr("من كل 100 ج.م في الفواتير اللي عليها خدمة أو ضريبة، حوالي ${t.perHundred} راحوا فيهم.", "About ${t.perHundred} of every EGP 100 on bills with service or VAT went to them."),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 22.sp),
        )
    }
}

@Composable
private fun Locked(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(AppColors.Hero).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIconView(AppIcon.Lock, size = 22.dp, tint = AppColors.Action)
        Column(Modifier.weight(1f)) {
            Text(tr("فلوسك راحت فين بالظبط؟", "Where exactly did it go?"), style = MaterialTheme.typography.titleMedium.copy(color = AppColors.OnHero, fontSize = 15.sp))
            Text(tr("التصنيف، الأصناف اللي سعرها زاد، والخدمة والضريبة، مع Pro", "Categories, items that got pricier, service and VAT, with Pro"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.HeroInk2, fontSize = 12.sp))
        }
        AppIconView(AppIcon.ChevronLeft, size = 18.dp, tint = AppColors.Action)
    }
}
