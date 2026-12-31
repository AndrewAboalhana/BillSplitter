/**
 * HomeScreen — the first tab (canvas "Split — New Identity" › Bill flow › Home / Home first time).
 *
 * Layout, top to bottom (RTL):
 * 1. Header: small date line (Cairo time) + big greeting with the user's name; at the end a white 44dp bell circle
 *    (coral dot when there are unread notifications) → Notifications.
 * 1c. «قسمتك» cards (server-driven season).
 * 2. Hero (forest card):
 *    - signed in with groups → "إجمالي رصيدك" net balance, two tiles (ليك / عليك) and the lime "سوّي الحساب" pill;
 *    - otherwise → scan call-to-action (lime "صوّر فاتورة" + "أدخل يدوي" link) and today's scan quota.
 * 3. Scan card (only when the balance hero is shown): white row with a lime camera tile and the quota caption.
 * 4. "جروباتك" + "الكل": up to 3 group tiles (icon tile, name, my balance in teal/coral or "متسوّي").
 * 4b. "قريباً مع Split" + "خصومات للي بيقسموا": horizontal carousel of 230×118 offer cards (forest / lime / peach
 *    cycling), each with a "قريباً · مع split." outline chip, the deal headline, and "shop · subtitle". Hidden when empty.
 * 5. "آخر الفواتير" + "السجل": last bills in one white card, or "إزاي بتشتغل؟" rows on a first run.
 * The tab bar (with the centre scan button) comes from [StepScaffold] via `tab = AppTab.Home`.
 *
 * State: [HomeUiState]; actions: [HomeIntent]; navigation: [HomeUiEffect] handled by AppRoot.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.home.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import com.billsplitter.app.feature.offers.domain.model.Offer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.AppTab
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.FeatureRow
import com.billsplitter.app.core.ui.HeroCard
import com.billsplitter.app.core.ui.HeroStat
import com.billsplitter.app.core.ui.IconTile
import com.billsplitter.app.core.ui.ListRow
import com.billsplitter.app.core.ui.LocalAccountBadge
import com.billsplitter.app.core.ui.LocalTabAction
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.TextLink
import com.billsplitter.app.core.ui.currencyLabel
import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.core.ui.formatCents
import com.billsplitter.app.core.ui.formatDateTime
import com.billsplitter.app.core.ui.friendlyDate
import com.billsplitter.app.core.ui.greeting
import com.billsplitter.app.core.ui.nowMs
import com.billsplitter.app.feature.groups.domain.usecase.GroupOverview
import org.koin.compose.viewmodel.koinViewModel

/** Route entry: wires the ViewModel, effects and AppRoot navigation callbacks. */
@Composable
fun HomeScreen(
    onNavigateToScan: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToGroups: () -> Unit,
    onNavigateToGroup: () -> Unit,
    onNavigateToSettle: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToRecap: () -> Unit,
    onNavigateToHomeTab: (com.billsplitter.app.feature.household.presentation.HomeTab) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            HomeUiEffect.Navigation.ToScan -> onNavigateToScan()
            HomeUiEffect.Navigation.ToSettings -> onNavigateToSettings()
            HomeUiEffect.Navigation.ToGroups -> onNavigateToGroups()
            HomeUiEffect.Navigation.ToGroup -> onNavigateToGroup()
            HomeUiEffect.Navigation.ToSettle -> onNavigateToSettle()
            HomeUiEffect.Navigation.ToNotifications -> onNavigateToNotifications()
            HomeUiEffect.Navigation.ToRecap -> onNavigateToRecap()
            is HomeUiEffect.Navigation.ToHomeTab -> onNavigateToHomeTab(effect.tab)
        }
    }
    // Balances change from other screens (new expense, settlement): refresh every time Home is shown.
    LaunchedEffect(Unit) { viewModel.onIntent(HomeIntent.Refresh) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(uiState, snackbar, viewModel::onIntent)
}

/** Stateless Home UI; see the file KDoc for the section order. */
@Composable
private fun HomeContent(uiState: HomeUiState, snackbar: SnackbarHostState, onIntent: (HomeIntent) -> Unit) {
    uiState.openOffer?.let { com.billsplitter.app.feature.offers.presentation.OfferDetailsSheet(it) { onIntent(HomeIntent.OfferDismissed) } }
    val badge = LocalAccountBadge.current
    val openTab = LocalTabAction.current
    val now = nowMs()
    StepScaffold(snackbar = snackbar, tab = AppTab.Home) {
        // 1. Header
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(friendlyDate(now), style = MaterialTheme.typography.bodySmall)
                Text(
                    uiState.userName?.let { "${greeting(now)} ${tr("يا", "")} $it".replace("  ", " ") } ?: tr("أهلاً بيك", "Welcome"),
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                )
            }
            BellButton(hasDot = uiState.unreadCount > 0) { onIntent(HomeIntent.NotificationsClicked) }
        }

        // 1b. Server banner (maintenance / announcement)
        if (uiState.banner.isNotBlank()) com.billsplitter.app.core.ui.InfoStrip(uiState.banner, if (uiState.bannerWarning) com.billsplitter.app.core.ui.StripKind.Warning else com.billsplitter.app.core.ui.StripKind.Info)

        // 1c. «قسمتك» (year / month), only in season
        uiState.recapCards.forEach { card -> com.billsplitter.app.feature.recap.presentation.RecapHomeCard(card) { onIntent(HomeIntent.RecapClicked(card)) } }

        // 2. Hero
        when {
            uiState.hasBalances -> BalanceHero(uiState, onIntent)
            !uiState.groupsDone -> com.billsplitter.app.core.ui.SkeletonBox(height = 230.dp, radius = 28.dp)
            else -> ScanHero(badge.text, onIntent)
        }

        // 2b. «بيتنا»: what home needs + the next bill
        HomeSection(uiState, onIntent)

        // 3. Scan card (balance users still need a one-tap scan)
        if (uiState.hasBalances || !uiState.groupsDone) ScanCard(badge.text) { onIntent(HomeIntent.NewBillClicked) }

        // 4. Groups
        if (uiState.groups.isNotEmpty()) {
            SectionHeader(tr("جروباتك", "Your groups"), tr("الكل", "See all")) { openTab(AppTab.Groups) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.groups.take(3).forEachIndexed { i, g -> GroupTile(g, i, Modifier.weight(1f)) { onIntent(HomeIntent.GroupClicked(g.group.id)) } }
                repeat(3 - uiState.groups.size.coerceAtMost(3)) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
            }
        }

        if (!uiState.groupsDone) com.billsplitter.app.core.ui.GroupTilesSkeleton()

        // 4b. Upcoming offers
        if (uiState.offersEnabled && uiState.offers.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text(tr("عروض Split", "Split deals"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(tr("خصومات للي بيقسموا", "Deals for splitters"), style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.offers.forEachIndexed { i, o -> OfferCard(o, i) { onIntent(HomeIntent.OfferClicked(o)) } }
            }
        }

        // 5. Recent bills / how it works
        if (uiState.recent.isNotEmpty()) {
            SectionHeader(tr("آخر الفواتير", "Recent bills"), tr("السجل", "History")) { openTab(AppTab.History) }
            SplitCard(gap = 0.dp) {
                uiState.recent.forEachIndexed { i, e ->
                    if (i > 0) RowDivider()
                    ListRow(
                        title = e.merchant.ifBlank { formatDateTime(e.createdAtMs + 2 * 3_600_000L) },
                        caption = tr("${e.people.size} أشخاص · ${e.itemCount} أصناف", "${e.people.size} people · ${e.itemCount} items"),
                        leading = { IconTile(AppIcon.Receipt, if (i % 2 == 0) AppColors.Mint else AppColors.Peach, if (i % 2 == 0) AppColors.OnMint else AppColors.OnPeach, size = 42.dp, iconSize = 20.dp) },
                        trailing = "${e.total.format2()} ${currencyLabel(e.currency)}",
                    )
                }
            }
        } else if (uiState.groupsDone && !uiState.hasBalances) {
            Text(tr("إزاي بتشتغل؟", "How does it work?"), style = MaterialTheme.typography.titleMedium)
            SplitCard(gap = 14.dp) {
                HowRow(AppIcon.Camera, tr("صوّر الفاتورة", "Snap the receipt"), tr("بنقرا الأصناف والأسعار لوحدنا", "We read the items and prices for you"))
                HowRow(AppIcon.Users, tr("وزّع على صحابك", "Split with friends"), tr("وكل واحد يختار اللي أكله", "Everyone picks what they ate"))
                HowRow(AppIcon.Receipt, tr("شوف حساب كل واحد", "See each person's share"), tr("شامل الخدمة والضريبة", "Including service and VAT"))
            }
        }
    }
}

/** Cards of my home group(s); before there is one, a single card that starts it (it can be hidden for good). */
@Composable
private fun HomeSection(uiState: HomeUiState, onIntent: (HomeIntent) -> Unit) {
    val catalog = uiState.homeCatalog ?: return
    uiState.homes.orEmpty().take(2).forEach { h ->
        com.billsplitter.app.feature.household.presentation.HomeGroupCards(h, catalog, uiState.shoppingOn, uiState.homeBillsOn) { tab, start -> onIntent(HomeIntent.HomeGroupClicked(h.groupId, tab, start)) }
    }
    if (uiState.homes?.isEmpty() == true && uiState.shoppingOn && !uiState.homeSetupHidden && uiState.userName != null) {
        com.billsplitter.app.feature.household.presentation.HomeStartCard(catalog, { onIntent(HomeIntent.HomeSetupClicked) }, { onIntent(HomeIntent.HomeSetupHidden) })
        uiState.homeSetupError?.let { com.billsplitter.app.core.ui.InfoStrip(it, com.billsplitter.app.core.ui.StripKind.Error) }
    }
    if (uiState.homeSetupOpen) com.billsplitter.app.core.ui.ChoiceDialog(
        tr("أنهي جروب هو البيت؟", "Which group is your home?"),
        uiState.groups.take(5).map { g -> g.group.name to { onIntent(HomeIntent.HomeGroupPicked(g.group.id)) } } + (tr("اعمل جروب جديد للبيت", "Make a new group for home") to { onIntent(HomeIntent.HomeGroupPicked(null)) }),
        { onIntent(HomeIntent.HomeSetupClosed) },
    )
}

/** Forest hero with the net balance across groups, owed/owe tiles and "Settle up". */
@Composable
private fun BalanceHero(uiState: HomeUiState, onIntent: (HomeIntent) -> Unit) {
    val net = uiState.netCents
    HeroCard {
        Text(tr("إجمالي رصيدك", "Total balance"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f)))
        Text(
            (if (net >= 0) "+ " else "− ") + "${(if (net >= 0) net else -net).formatCents()} ${tr("ج.م", "EGP")}",
            style = MaterialTheme.typography.headlineLarge.copy(color = AppColors.OnHero, fontWeight = FontWeight.Bold),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroStat(tr("ليك", "You are owed"), uiState.owedCents.formatCents(), AppColors.Action, Modifier.weight(1f))
            HeroStat(tr("عليك", "You owe"), uiState.oweCents.formatCents(), Color(0xFFFFB59F), Modifier.weight(1f))
        }
        PillButton(tr("سوّي الحساب", "Settle up"), { onIntent(HomeIntent.SettleUpClicked) }, Modifier.fillMaxWidth(), icon = AppIcon.Calc)
    }
}

/** Forest hero for guests / users without groups: scan CTA + manual entry + today's quota. */
@Composable
private fun ScanHero(quota: String, onIntent: (HomeIntent) -> Unit) {
    HeroCard {
        Text(tr("صوّر الفاتورة ونقسمها في ثواني", "Snap the receipt, we split it in seconds"), style = MaterialTheme.typography.titleLarge.copy(color = AppColors.OnHero, fontWeight = FontWeight.Bold))
        Text(quota, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.75f)))
        PillButton(tr("صوّر فاتورة", "Scan a receipt"), { onIntent(HomeIntent.NewBillClicked) }, Modifier.fillMaxWidth(), icon = AppIcon.Camera)
        TextLink(tr("أدخل الأصناف يدوي", "Enter items manually"), { onIntent(HomeIntent.ManualEntryClicked) }, color = AppColors.Action)
    }
}

/** White row: lime camera tile, "صوّر فاتورة" + quota caption, chevron. */
@Composable
private fun ScanCard(quota: String, onClick: () -> Unit) {
    SplitCard(Modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick), padding = 14.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(AppIcon.Camera, AppColors.Action, AppColors.OnAction)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tr("صوّر فاتورة", "Scan a receipt"), style = MaterialTheme.typography.titleMedium)
                Text(tr("نقرا الأصناف ونقسّمها في ثواني · ", "We read and split it in seconds · ") + quota, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            AppIconView(AppIcon.ChevronLeft, size = 18.dp, tint = AppColors.Text2)
        }
    }
}

/** White 44dp circle with the bell; small coral dot at the top corner when there is something new. */
@Composable
private fun BellButton(hasDot: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(AppColors.Card).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        AppIconView(AppIcon.Bell, size = 20.dp, tint = AppColors.Text)
        if (hasDot) Box(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 11.dp).size(8.dp).clip(CircleShape).background(Color(0xFFC2462B)))
    }
}

/** One 230×118 offer card; colours cycle forest → lime → peach like the canvas. Decorative circle in the bottom corner. */
@Composable
private fun OfferCard(offer: Offer, index: Int, onClick: () -> Unit) {
    val (bg, fg) = when (index % 3) {
        0 -> AppColors.Hero to AppColors.Action
        1 -> AppColors.Action to AppColors.OnAction
        else -> AppColors.Peach to AppColors.OnPeach
    }
    Box(Modifier.width(230.dp).height(118.dp).clip(RoundedCornerShape(22.dp)).background(bg).clickable(onClick = onClick)) {
        Box(Modifier.align(Alignment.BottomStart).offset(x = (-24).dp, y = 24.dp).size(90.dp).clip(CircleShape).background(fg.copy(alpha = 0.12f)))
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(
                offer.badge.ifBlank { tr("مع split.", "with split.") } + if (offer.hasLocation) " · " + tr("على الخريطة", "on map") else "",
                style = MaterialTheme.typography.labelSmall.copy(color = fg, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.border(1.5.dp, fg, RoundedCornerShape(999.dp)).padding(horizontal = 9.dp, vertical = 2.dp),
            )
            Text(offer.title, style = MaterialTheme.typography.titleLarge.copy(color = fg, fontWeight = FontWeight.Bold, fontSize = 22.sp), maxLines = 1)
            val sub = listOf(offer.shopName, offer.subtitle).filter { it.isNotBlank() }.joinToString(" · ")
            Text(sub, style = MaterialTheme.typography.bodySmall.copy(color = fg.copy(alpha = 0.85f)), maxLines = 1)
        }
    }
}

/** Section title with a muted action on the other side ("الكل", "السجل"). */
@Composable
private fun SectionHeader(title: String, action: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp), modifier = Modifier.weight(1f))
        Text(action, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), modifier = Modifier.clickable(onClick = onAction).padding(6.dp))
    }
}

/** Group tile: tinted icon tile, name, my balance (teal = owed to me, coral = I owe, grey = settled). */
@Composable
private fun GroupTile(g: GroupOverview, index: Int, modifier: Modifier, onClick: () -> Unit) {
    val bal = g.myBalanceCents ?: 0L
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(AppColors.Card).clickable(onClick = onClick).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        com.billsplitter.app.core.ui.GroupIconTile(com.billsplitter.app.core.ui.GroupIcon.of(g.group.icon), size = 34.dp, iconSize = 18.dp)
        Text(g.group.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
        Text(
            when { g.myBalanceCents == null -> "—"; bal > 0 -> "+ ${bal.formatCents()}"; bal < 0 -> "− ${(-bal).formatCents()}"; else -> tr("متسوّي", "Settled up") },
            style = MaterialTheme.typography.bodySmall.copy(
                color = when { bal > 0 -> AppColors.Green; bal < 0 -> AppColors.Red; else -> AppColors.Text2 },
                fontWeight = if (bal != 0L) FontWeight.SemiBold else FontWeight.Normal,
            ),
            maxLines = 1,
        )
    }
}

/** One "how it works" row: mint icon tile + title + caption. */
@Composable
private fun HowRow(icon: AppIcon, title: String, caption: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, AppColors.Mint, AppColors.OnMint, size = 40.dp, iconSize = 20.dp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(caption, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview
@Composable
private fun HomePreview() {
    AppTheme { HomeContent(HomeUiState(), remember { SnackbarHostState() }) {} }
}
