/**
 * MemberSummaryScreen — one member: what they paid for, what their share is made of, and how the balance adds up.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.IconTile
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.MoneyText
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SoftButton
import com.billsplitter.app.core.ui.SpendCategory
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.groupedCents
import com.billsplitter.app.core.ui.shortDay
import com.billsplitter.app.core.ui.toInputText
import com.billsplitter.app.feature.groupsummary.domain.OpenedMember
import com.billsplitter.app.feature.groupsummary.domain.model.MemberDetail
import com.billsplitter.app.feature.groupsummary.domain.model.SharePart
import com.billsplitter.app.feature.groupsummary.domain.model.SummaryPeriod
import com.billsplitter.app.feature.profile.presentation.AvatarImage
import kotlin.math.roundToInt
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MemberSummaryScreen(onNavigateBack: () -> Unit, viewModel: MemberSummaryViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.onIntent(MemberSummaryIntent.Load) }
    CollectEffects(viewModel.effect) { effect -> when (effect) { MemberSummaryUiEffect.Navigation.NavigateBack -> onNavigateBack() } }
    MemberSummaryContent(uiState, viewModel::onIntent)
}

@Composable
internal fun MemberSummaryContent(uiState: MemberSummaryUiState, onIntent: (MemberSummaryIntent) -> Unit) {
    val o = uiState.opened
    val d = uiState.detail
    StepScaffold(
        remember { SnackbarHostState() },
        title = if (o?.member?.isMe == true) tr("ملخصك", "Your summary") else tr("ملخص ${o?.member?.name.orEmpty()}", "${o?.member?.name.orEmpty()}'s summary"),
        titleCaption = o?.let { if (it.period == SummaryPeriod.Month) it.groupName + tr(" · الشهر ده", " · this month") else it.groupName },
        topBack = { onIntent(MemberSummaryIntent.BackClicked) },
    ) {
        if (o == null) return@StepScaffold
        Header(o, d?.balanceCents ?: o.member.balanceCents)
        when {
            uiState.errorMessage != null -> {
                InlineError(uiState.errorMessage)
                SoftButton(tr("جرّب تاني", "Try again"), { onIntent(MemberSummaryIntent.Load) }, Modifier.fillMaxWidth())
            }
            d == null -> LoadingBlock()
            else -> {
                SplitCard(gap = 0.dp) {
                    SectionHead(tr("المدفوع في إيه", "Paid for"), d.paidCents, o.currency)
                    d.paid.forEach { e -> ExpenseLine(e.category, e.title, shortDay(e.date) + if (e.totalCents != e.cents) tr(" · من أصل ${e.totalCents.groupedCents()}", " · of ${e.totalCents.groupedCents()}") else "", e.cents, o.currency) }
                }
                SplitCard(gap = 0.dp) {
                    SectionHead(tr("النصيب من إيه", "Share of"), d.shareCents, o.currency)
                    d.share.forEach { e ->
                        ExpenseLine(e.category, e.title, shortDay(e.date) + " · " + if (e.parts.isNotEmpty()) tr("بالأصناف", "by items") else tr("متقسم على ${e.people}", "split between ${e.people}"), e.cents, o.currency)
                        if (e.parts.isNotEmpty()) Parts(e.parts)
                    }
                }
                // The transfers aren't tied to a month, so the sum only works for the whole story.
                if (o.period == SummaryPeriod.All) HowItAddsUp(d, o.currency)
            }
        }
    }
}

@Composable
private fun Header(o: OpenedMember, balance: Long) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(AppColors.Hero).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AvatarImage(o.member.avatarUrl, o.member.name, 56.dp)
        Column(Modifier.weight(1f)) {
            Text(o.member.name, style = MaterialTheme.typography.titleLarge.copy(color = AppColors.OnHero, fontSize = 20.sp, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when { balance > 0 -> tr("المستحق من الجروب", "Still to get back"); balance < 0 -> tr("المطلوب للجروب", "Still owed to the group"); else -> tr("الحساب متسوّي", "All settled") },
                style = MaterialTheme.typography.bodySmall.copy(color = AppColors.HeroInk2, fontSize = 13.sp),
            )
        }
        if (balance != 0L) MoneyText(kotlin.math.abs(balance), o.currency, size = 24.sp, color = if (balance > 0) AppColors.Action else AppColors.HeroOwe, unitColor = AppColors.HeroInk2)
    }
}

@Composable
private fun SectionHead(title: String, cents: Long, currency: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        MoneyText(cents, currency, size = 20.sp)
    }
}

@Composable
private fun ExpenseLine(category: String, title: String, caption: String, cents: Long, currency: String) {
    val cat = SpendCategory.of(category)
    val (bg, ink) = when (cat) {
        SpendCategory.HomeBills, SpendCategory.Dessert -> AppColors.Peach to AppColors.OnPeach
        SpendCategory.Food, SpendCategory.Coffee, SpendCategory.Drinks -> AppColors.Mint to AppColors.OnMint
        SpendCategory.Transport, SpendCategory.Fun -> AppColors.Bg3 to AppColors.Purple
        else -> AppColors.Bg3 to AppColors.Text2
    }
    RowDivider()
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconTile(cat.icon, bg, ink, size = 38.dp, iconSize = 19.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(caption, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        MoneyText(cents, currency, size = 16.sp)
    }
}

/** Items one by one, then service + VAT together, then whatever else (discount, delivery, tip). */
@Composable
private fun Parts(parts: List<SharePart>) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AppColors.Bg3.copy(alpha = if (AppColors.isDark) 1f else 0.55f)).padding(horizontal = 14.dp, vertical = 8.dp)) {
        parts.filter { it.kind == "item" }.forEach { PartLine(itemLabel(it), it.cents) }
        val charges = parts.filter { it.kind == "service" || it.kind == "vat" }
        if (charges.isNotEmpty()) PartLine(
            when { charges.none { it.kind == "vat" } -> tr("خدمة", "Service"); charges.none { it.kind == "service" } -> tr("ضريبة", "VAT"); else -> tr("خدمة وضريبة", "Service and VAT") },
            charges.sumOf { it.cents },
        )
        parts.filter { it.kind == "other" }.sumOf { it.cents }.takeIf { it != 0L }?.let { PartLine(if (it < 0) tr("خصم", "Discount") else tr("توصيل وبقشيش", "Delivery and tip"), it) }
    }
    Box(Modifier.height(12.dp))
}

/** "Pizza × 2", "Pizza (نص)" for a shared one, plain name for exactly one. */
internal fun itemLabel(p: SharePart): String {
    val u = (p.units * 100).roundToInt()
    return when {
        u == 100 -> p.name
        u % 100 == 0 -> "${p.name} × ${u / 100}"
        u == 50 -> tr("${p.name} (نص)", "${p.name} (half)")
        u < 100 -> tr("${p.name} (جزء)", "${p.name} (part)")
        else -> "${p.name} × ${(u / 100.0).toInputText()}"
    }
}

@Composable
private fun PartLine(label: String, cents: Long) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text, fontSize = 13.5.sp))
        Text(cents.groupedCents(), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun HowItAddsUp(d: MemberDetail, currency: String) {
    SplitCard(gap = 0.dp) {
        Text(tr("الحساب جه منين", "How it adds up"), Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.titleMedium)
        SumLine(tr("المدفوع", "Paid"), d.paidCents.groupedCents())
        RowDivider()
        SumLine(tr("النصيب", "Share"), (-d.shareCents).groupedCents())
        d.transfers.forEach { t ->
            RowDivider()
            SumLine(if (t.cents > 0) tr("تحويل لـ ${t.name}", "Sent to ${t.name}") else tr("تحويل من ${t.name}", "Received from ${t.name}"), t.cents.groupedCents())
        }
        RowDivider()
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when { d.balanceCents > 0 -> tr("المتبقي (مستحق)", "Still to get back"); d.balanceCents < 0 -> tr("المتبقي (مطلوب)", "Still owed"); else -> tr("المتبقي", "Left") },
                Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            )
            MoneyText(kotlin.math.abs(d.balanceCents), currency, size = 16.sp, color = if (d.balanceCents < 0) AppColors.Red else AppColors.Green)
        }
    }
}

@Composable
private fun SumLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
    }
}
