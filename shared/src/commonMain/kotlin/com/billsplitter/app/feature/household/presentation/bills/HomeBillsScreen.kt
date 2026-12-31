/**
 * HomeBillsScreen — «فواتير البيت» (design sheet "bills", boards 2–9): what is left this month, this week, later, paid. Sheets are in HomeBillsSheets.kt.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.bills

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.SkeletonBox
import com.billsplitter.app.feature.household.domain.model.BillPerson
import com.billsplitter.app.feature.household.domain.model.HomeBill
import com.billsplitter.app.feature.household.presentation.CheckCircle
import com.billsplitter.app.feature.household.presentation.Cta
import com.billsplitter.app.feature.household.presentation.CtaKind
import com.billsplitter.app.feature.household.presentation.Head
import com.billsplitter.app.feature.household.presentation.HomeBar
import com.billsplitter.app.feature.household.presentation.HomeCard
import com.billsplitter.app.feature.household.presentation.HomeChip
import com.billsplitter.app.feature.household.presentation.HomeIntro
import com.billsplitter.app.feature.household.presentation.HomeScaffold
import com.billsplitter.app.feature.household.presentation.HomeTab
import com.billsplitter.app.feature.household.presentation.HomeTabs
import com.billsplitter.app.feature.household.presentation.HomeTabsInfo
import com.billsplitter.app.feature.household.presentation.HomeTabsIntent
import com.billsplitter.app.feature.household.presentation.HomeTabsViewModel
import com.billsplitter.app.feature.household.presentation.Line
import com.billsplitter.app.feature.household.presentation.Picture
import com.billsplitter.app.feature.household.presentation.PictureTile
import com.billsplitter.app.feature.household.presentation.ProgressLine
import com.billsplitter.app.feature.household.presentation.homeMoney
import com.billsplitter.app.feature.household.presentation.joinNames
import com.billsplitter.app.feature.household.presentation.strong
import com.billsplitter.app.feature.household.presentation.sub
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeBillsScreen(onNavigateBack: () -> Unit, onSelectTab: (HomeTab) -> Unit) {
    val viewModel: HomeBillsViewModel = koinViewModel()
    val tabs: HomeTabsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tabsState by tabs.uiState.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effect) { effect -> when (effect) { HomeBillsUiEffect.Navigation.NavigateBack -> onNavigateBack() } }
    LifecycleResumeEffect(Unit) {
        tabs.onIntent(HomeTabsIntent.Refresh); viewModel.onIntent(HomeBillsIntent.Refresh)
        onPauseOrDispose { viewModel.onIntent(HomeBillsIntent.Hidden) }
    }
    HomeBillsContent(uiState, tabsState.info ?: HomeTabsInfo(shopping = false, bills = true), onSelectTab, viewModel::onIntent)
    HomeBillsSheets(uiState, viewModel::onIntent)
}

@Composable
internal fun HomeBillsContent(s: HomeBillsUiState, tabs: HomeTabsInfo, onSelectTab: (HomeTab) -> Unit, onIntent: (HomeBillsIntent) -> Unit) {
    val b = s.bills; val back = { onIntent(HomeBillsIntent.BackClicked) }; val toastClick = { onIntent(HomeBillsIntent.ToastClicked) }
    val faces = b?.members.orEmpty().map { it.face() }
    if (b == null || s.catalog == null) {
        HomeScaffold(s.name, back, s.toast, toastClick) {
            if (s.errorMessage != null) {
                Spacer(Modifier.height(24.dp)); EmptyState(AppIcon.WifiOff, tr("مش قادر أفتح الفواتير", "Can't open the bills"), s.errorMessage)
                Cta(tr("جرّب تاني", "Try again"), { onIntent(HomeBillsIntent.Refresh) }, Modifier.fillMaxWidth().padding(top = 16.dp), CtaKind.Soft)
            } else Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { SkeletonBox(height = 52.dp, radius = 26.dp); SkeletonBox(height = 150.dp, radius = 28.dp); SkeletonBox(height = 280.dp, radius = 26.dp) }
        }
        return
    }
    if (!b.isHome) {
        HomeScaffold(s.name, back, s.toast, toastClick, faces) { HomeIntro(listOf("elec", "water", "net", "rent").map(s::picture), tabs.shopping, tabs.bills, b.writable, s.isBusy) { onIntent(HomeBillsIntent.TurnOnClicked) } }
        return
    }
    HomeScaffold(
        s.name, back, s.toast, toastClick, faces,
        bar = if (b.writable) ({ HomeBar { Cta(tr("ضيف فاتورة أو ميعاد", "Add a bill"), { onIntent(HomeBillsIntent.AddClicked) }, Modifier.weight(1f), icon = AppIcon.Plus) } }) else null,
    ) {
        HomeTabs(tabs.copy(billCount = b.bills.count { it.daysLeft < 2 }), HomeTab.Bills, onSelectTab, Modifier.padding(top = 14.dp))
        if (b.bills.isEmpty() && b.done.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf("elec", "water", "gas", "net").forEach { PictureTile(s.picture(it), 60.dp) } }
                Text(tr("ضيف أول فاتورة", "Add the first bill"), style = strong(20), modifier = Modifier.padding(top = 20.dp))
                Text(tr("على مين، وامتى، ونفكّركم قبلها بـ 3 أيام", "Who it's for and when. We remind you 3 days before"), style = sub(14), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }
            return@HomeScaffold
        }
        Column(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppColors.Hero).padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(tr("فاضل على البيت الشهر ده", "Left to pay this month"), style = sub().copy(color = AppColors.HeroInk2))
            Text(homeMoney(b.leftCents, b.currency), style = strong(32).copy(color = AppColors.OnHero, fontWeight = FontWeight.Bold, lineHeight = strong(32).fontSize * 1.5f))
            Spacer(Modifier.height(10.dp)); ProgressLine(b.paidCents / (b.paidCents + b.leftCents).coerceAtLeast(1L).toFloat(), AppColors.OnHero.copy(alpha = 0.16f), AppColors.Action)
            Text(tr("اتدفع ${homeMoney(b.paidCents, b.currency)}", "Paid ${homeMoney(b.paidCents, b.currency)}"), style = sub().copy(color = AppColors.HeroInk2), modifier = Modifier.padding(top = 6.dp))
        }
        Section(s, tr("الأسبوع ده", "This week"), b.bills.filter { it.daysLeft < 7 }, onIntent)
        Section(s, tr("بعد كده", "Later"), b.bills.filter { it.daysLeft >= 7 }, onIntent)
        if (b.done.isNotEmpty()) {
            Head(tr("اتدفعت", "Paid"))
            HomeCard(h = 14.dp, v = 4.dp) {
                b.done.forEachIndexed { i, d ->
                    if (i > 0) Line()
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PictureTile(s.picture(d.kind), 44.dp)
                        Column(Modifier.weight(1f)) { Text(s.title(d.kind, d.name), style = strong()); Text(tr("دفع: ", "By ") + joinNames(d.by.mapNotNull { m -> b.member(m)?.let { if (it.isMe) tr("إنت", "you") else it.name } }), style = sub()) }
                        Text(homeMoney(d.cents, b.currency), style = sub()); CheckCircle(true)
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(s: HomeBillsUiState, title: String, bills: List<HomeBill>, onIntent: (HomeBillsIntent) -> Unit) {
    if (bills.isEmpty()) return
    val b = s.bills ?: return
    Head(title)
    HomeCard(h = 14.dp, v = 4.dp) {
        bills.forEachIndexed { i, x ->
            if (i > 0) Line()
            val mine = x.isMine(s.me); val far = x.daysLeft >= 28
            BillRow(
                s.picture(x.kind), s.title(x.kind, x.name), x.cents?.let { homeMoney(it, b.currency) }, x.daysLeft,
                peopleLine(x.people.mapNotNull { id -> b.member(id)?.let { BillPerson(it.name, it.isMe) } }, x.shared, x.paid.size, b.member(x.claimedBy)?.let { BillPerson(it.name, it.isMe) }),
                button = if (!b.writable) null else if (mine) tr("دفعتها", "I paid") else if (x.nudgedToday) tr("اتبعت", "Sent") else tr("فكّر", "Remind"), lime = mine && !far,
                onButton = { onIntent(if (mine) HomeBillsIntent.PayClicked(x.id) else HomeBillsIntent.RemindClicked(x.id)) }, onClick = { onIntent(HomeBillsIntent.BillClicked(x.id)) },
            )
        }
    }
}

/** One bill, also used by the Home card: picture, name + amount, when + who, and the one thing to do. */
@Composable
internal fun BillRow(picture: Picture, title: String, amount: String?, daysLeft: Int, people: String, button: String?, lime: Boolean, onButton: () -> Unit, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PictureTile(picture, 50.dp)
            Column(Modifier.weight(1f)) {
                // one text, so a long name wraps with its amount instead of losing letters
                val small = sub()
                Text(
                    buildAnnotatedString { append(title); append("  "); withStyle(SpanStyle(color = small.color, fontSize = small.fontSize, fontWeight = small.fontWeight)) { append((amount ?: tr("المبلغ لسه", "No amount yet")).replace(' ', '\u00A0')) } },
                    style = strong(), maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = if (daysLeft < 0) AppColors.Red else if (daysLeft < 2) AppColors.Text else AppColors.Text2, fontWeight = if (daysLeft < 2) FontWeight.SemiBold else FontWeight.Normal)) { append(whenLabel(daysLeft)) }
                        append(" · $people")
                    },
                    style = sub(), maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (button != null) HomeChip(button, lime = lime, onClick = onButton)
    }
}

/** "Today", "Tomorrow", "In 5 days", "3 days late". */
internal fun whenLabel(d: Int): String = when {
    d < -2 -> if (-d <= 10) tr("متأخرة ${-d} أيام", "${-d} days late") else tr("متأخرة ${-d} يوم", "${-d} days late")
    d == -2 -> tr("متأخرة يومين", "2 days late"); d == -1 -> tr("كانت امبارح", "Was due yesterday"); d == 0 -> tr("النهارده", "Today"); d == 1 -> tr("بكرة", "Tomorrow"); d == 2 -> tr("بعد يومين", "In 2 days")
    d <= 10 -> tr("بعد $d أيام", "In $d days"); else -> tr("بعد $d يوم", "In $d days")
}

/** Who it is on, in a few words. Me first. */
internal fun peopleLine(people: List<BillPerson>, shared: Boolean, paid: Int, claimed: BillPerson?): String {
    val names = people.sortedByDescending { it.isMe }.map { if (it.isMe) tr("إنت", "You") else it.name }
    return when {
        claimed != null -> if (claimed.isMe) tr("إنت هتدفعها", "You're paying it") else tr("${claimed.name} هيدفعها", "${claimed.name} is paying it")
        people.size < 2 -> if (people.firstOrNull()?.isMe == true) tr("عليك", "Yours") else tr("على ", "") + names.firstOrNull().orEmpty()
        shared -> tr("دفع $paid من ${people.size}", "$paid of ${people.size} paid")
        names.size > 3 -> tr("أي حد من ${names.size}", "Any of ${names.size}")
        else -> joinNames(names, or = true)
    }
}
