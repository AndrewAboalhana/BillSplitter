/**
 * GroupSummaryScreen — «ملخص الجروب»: group total, who paid what, whose turn is next. Tap a member for the details.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.LimeTabs
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.MoneyText
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SoftButton
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.groupedCents
import com.billsplitter.app.feature.groupsummary.domain.model.GroupSpending
import com.billsplitter.app.feature.groupsummary.domain.model.MemberSpending
import com.billsplitter.app.feature.groupsummary.domain.model.SummaryPeriod
import com.billsplitter.app.feature.profile.presentation.AvatarImage
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GroupSummaryScreen(onNavigateBack: () -> Unit, onNavigateToMember: () -> Unit, viewModel: GroupSummaryViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.onIntent(GroupSummaryIntent.Load) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            GroupSummaryUiEffect.Navigation.NavigateBack -> onNavigateBack()
            GroupSummaryUiEffect.Navigation.ToMember -> onNavigateToMember()
        }
    }
    GroupSummaryContent(uiState, viewModel::onIntent)
}

@Composable
internal fun GroupSummaryContent(uiState: GroupSummaryUiState, onIntent: (GroupSummaryIntent) -> Unit) {
    val s = uiState.summary
    StepScaffold(
        remember { SnackbarHostState() }, title = tr("ملخص الجروب", "Group summary"), titleCaption = s?.name,
        topBack = { onIntent(GroupSummaryIntent.BackClicked) },
    ) {
        LimeTabs(listOf(tr("كل الوقت", "All time"), tr("الشهر ده", "This month")), uiState.period.ordinal) { onIntent(GroupSummaryIntent.PeriodSelected(SummaryPeriod.entries[it])) }
        when {
            s == null && uiState.errorMessage != null -> {
                InlineError(uiState.errorMessage)
                SoftButton(tr("جرّب تاني", "Try again"), { onIntent(GroupSummaryIntent.Load) }, Modifier.fillMaxWidth())
            }
            s == null -> LoadingBlock()
            s.expenseCount == 0 -> EmptyState(
                AppIcon.Receipt, tr("مفيش مصروفات", "No expenses"),
                if (uiState.period == SummaryPeriod.Month) tr("الجروب مصرفش حاجة الشهر ده.", "The group hasn't spent anything this month.") else tr("ضيف أول مصروف وهتلاقي الملخص هنا.", "Add the first expense and the summary shows up here."),
            )
            else -> {
                Totals(s)
                SplitCard(gap = 0.dp) {
                    Text(tr("كل واحد دفع كام", "Who paid what"), Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.titleMedium)
                    s.members.forEachIndexed { i, m ->
                        if (i > 0) RowDivider()
                        MemberRow(m, i, s.currency) { onIntent(GroupSummaryIntent.MemberClicked(m)) }
                    }
                }
                uiState.nextPayer?.let { NextPayer(it, s.members.indexOf(it)) }
                Text(
                    tr("محسوب بعد التسويات. اضغط على أي حد تشوف التفاصيل.", "Balances include settle-ups. Tap anyone to see the details."),
                    Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun Totals(s: GroupSpending) {
    val me = s.members.firstOrNull { it.isMe }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(AppColors.Hero).padding(20.dp)) {
        Text(tr("إجمالي مصاريف الجروب", "Group total"), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.HeroInk2, fontSize = 14.sp))
        MoneyText(s.totalCents, s.currency, size = if (s.totalCents >= 100_000_000L) 30.sp else 42.sp, color = AppColors.OnHero, unitColor = AppColors.HeroInk2, unitSize = 16.sp)
        if (me != null) Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroBox(tr("إنت دفعت", "You paid"), me.paidCents, s.currency, Modifier.weight(1f))
            HeroBox(tr("نصيبك", "Your share"), me.shareCents, s.currency, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeroBox(label: String, cents: Long, currency: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(AppColors.OnHero.copy(alpha = 0.08f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.HeroInk2, fontSize = 13.sp))
        MoneyText(cents, currency, size = 19.sp, color = AppColors.OnHero, unitColor = AppColors.HeroInk2)
    }
}

@Composable
private fun MemberRow(m: MemberSpending, index: Int, currency: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AvatarImage(m.avatarUrl, m.name, 44.dp, AppColors.avatarFill(index), AppColors.avatarInk(index))
        Column(Modifier.weight(1f)) {
            Text(if (m.isMe) tr("${m.name} (إنت)", "${m.name} (you)") else m.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val strong = SpanStyle(color = AppColors.Text, fontWeight = FontWeight.SemiBold)
            Text(
                buildAnnotatedString {
                    append(tr("المدفوع ", "Paid ")); withStyle(strong) { append(m.paidCents.groupedCents()) }
                    append(tr(" · النصيب ", " · share ")); withStyle(strong) { append(m.shareCents.groupedCents()) }
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 19.sp),
            )
        }
        Balance(m, currency)
        AppIconView(AppIcon.ChevronLeft, size = 16.dp, tint = AppColors.Text2)
    }
}

/** Neutral words on purpose: the app doesn't know whether a member is a man or a woman. */
@Composable
private fun Balance(m: MemberSpending, currency: String) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            when { m.balanceCents == 0L -> tr("متسوّي", "Settled"); m.balanceCents > 0 -> if (m.isMe) tr("ليك", "You get") else tr("مستحق", "Gets back"); else -> if (m.isMe) tr("عليك", "You owe") else tr("مطلوب", "Owes") },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
        )
        if (m.balanceCents != 0L) MoneyText(kotlin.math.abs(m.balanceCents), currency, size = 16.sp, color = if (m.balanceCents > 0) AppColors.Green else AppColors.Red)
    }
}

@Composable
private fun NextPayer(m: MemberSpending, index: Int) {
    SplitCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AvatarImage(m.avatarUrl, m.name, 44.dp, AppColors.avatarFill(index), AppColors.avatarInk(index))
            Column(Modifier.weight(1f)) {
                Text(if (m.isMe) tr("المرة الجاية عليك", "Your turn to pay next") else tr("المرة الجاية على ${m.name}", "${m.name}'s turn to pay next"), style = MaterialTheme.typography.titleMedium)
                Text(tr("علشان الحساب يقرب يتوازن من غير تحويلات", "Evens things out without transfers"), style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp))
            }
        }
    }
}
