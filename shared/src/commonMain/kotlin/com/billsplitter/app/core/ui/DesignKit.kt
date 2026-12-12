/**
 * DesignKit
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Figma "قسّم الحساب — Design System" components (file fPtSCW2N7lfOPZl6qvkKoi, page Design System).
 * Radii: md 16, lg 20, xl 24, 2xl 28, 3xl 32, pill 999. Spacing 4/8/12/16/20/24/32/40.
 * Layout direction comes from the theme (RTL), so "start"/"end" order matches the RTL variants of the file.
 */

/**
 * Split hero card: forest surface, radius 28, a teal disc and a lime bar drawn behind the content on the end side
 * (left in RTL), so they never change the layout (canvas "Split — New Identity").
 */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppColors.Hero)
            .drawBehind {
                val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                // Small corner accent only: a teal disc mostly outside the card and a short lime bar, both clear of the text.
                val d = 96.dp.toPx()
                val cx = if (rtl) 0f else size.width
                drawCircle(Color(0xFF1F8A70).copy(alpha = 0.45f), radius = d / 2, center = Offset(cx, 0f))
                val bw = 12.dp.toPx(); val bx = if (rtl) 26.dp.toPx() else size.width - 26.dp.toPx() - bw
                drawRoundRect(Color(0xFFC6F24E), topLeft = Offset(bx, -10.dp.toPx()), size = Size(bw, 44.dp.toPx()), cornerRadius = CornerRadius(bw / 2))
            }
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** Hero card with label, big amount and caption. [accentAmount] paints the amount lime (money owed to you). */
@Composable
fun TotalCard(label: String, amount: String, caption: String?, modifier: Modifier = Modifier, accentAmount: Boolean = false) {
    HeroCard(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f)))
        Text(amount, style = MaterialTheme.typography.headlineLarge.copy(color = if (accentAmount) AppColors.Action else AppColors.OnHero))
        if (caption != null) Text(caption, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.75f)))
    }
}

/** Figma PersonRow: surface, 1dp border, radius 24, padding 16. Avatar 44, name + caption, amount (Title/M). */
@Composable
fun PersonRow(
    avatar: String,
    colorIndex: Int,
    name: String,
    caption: String,
    trailing: String?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(AppColors.Card).border(BorderStroke(1.dp, AppColors.CardBorder), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(avatar, colorIndex, 44)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text(caption, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.titleLarge)
        trailingContent?.invoke()
    }
}

/**
 * Figma ItemRow. Unassigned: surface + 1dp border + empty 28dp ring. Assigned: tint/sage + 2dp primary border + filled check.
 * [selectable] = false is the "Plain" state (no ring).
 */
@Composable
fun ItemRowCard(
    name: String,
    caption: String,
    price: String,
    modifier: Modifier = Modifier,
    selectable: Boolean = true,
    assigned: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(20.dp)
    val bg = AppColors.Card
    val border = if (assigned) BorderStroke(2.dp, AppColors.Gold) else BorderStroke(2.dp, Color.Transparent)
    Row(
        modifier.fillMaxWidth().clip(shape).background(bg).border(border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (selectable) {
            // Canvas: 26dp rounded square, lime with a check when assigned to the active person.
            Box(
                Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(if (assigned) AppColors.Action else AppColors.Bg3),
                contentAlignment = Alignment.Center,
            ) { if (assigned) AppIconView(AppIcon.Check, size = 16.dp, tint = AppColors.OnAction) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            if (caption.isNotEmpty()) Text(caption, style = MaterialTheme.typography.bodySmall)
        }
        Text(price, style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
        trailingContent?.invoke(this)
    }
}

enum class BannerKind { Error, Warning, Info }

/** Figma Banner: Error = tint/blush + negative text, Warning = tint/apricot, Info = tint/sky. Radius 20, padding 16. */
@Composable
fun Banner(kind: BannerKind, text: String, modifier: Modifier = Modifier) {
    val (bg, ink, icon) = when (kind) {
        BannerKind.Error -> Triple(AppColors.Blush, AppColors.Red, AppIcon.Alert)
        BannerKind.Warning -> Triple(AppColors.Peach, AppColors.Text, AppIcon.Warning)
        BannerKind.Info -> Triple(AppColors.Sky, AppColors.Text, AppIcon.Info)
    }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(bg).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIconView(icon, size = 22.dp, tint = ink)
        Text(text, style = MaterialTheme.typography.bodyMedium.copy(color = ink), modifier = Modifier.weight(1f))
    }
}

/** Figma Toast: text/primary pill, bg/default text, Label/M centred. */
@Composable
fun ToastPill(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).background(AppColors.Text).padding(16.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Bg), textAlign = TextAlign.Center)
    }
}

/** Figma FeatureRow: surface card with a 44dp tint icon tile, title and caption. */
@Composable
fun FeatureRow(icon: AppIcon, title: String, caption: String, modifier: Modifier = Modifier, tint: Color = AppColors.Mint) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(AppColors.Card).border(BorderStroke(1.dp, AppColors.CardBorder), shape).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(tint), contentAlignment = Alignment.Center) {
            AppIconView(icon, size = 22.dp, tint = AppColors.Gold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(caption, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Canvas "Who ate what" person: 48dp avatar with a forest ring when active, name and running amount. */
@Composable
fun PersonPill(avatar: String, colorIndex: Int, name: String, amount: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.border(BorderStroke(2.5.dp, if (selected) AppColors.Gold else Color.Transparent), CircleShape).padding(3.dp)) { Avatar(avatar, colorIndex, 48) }
        Text(name, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text, fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Medium), maxLines = 1)
        Text(amount, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), maxLines = 1)
    }
}

/** One row of Figma BreakdownCard: muted label, value. */
@Composable
fun BreakdownRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2), modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

/** Figma BreakdownCard: surface, radius 24, padding 20, rows gap 12, divider, bold total row (Title/M). */
@Composable
fun BreakdownCard(rows: List<Pair<String, String>>, totalLabel: String, totalValue: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(AppColors.Card).border(BorderStroke(1.dp, AppColors.CardBorder), shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        rows.forEach { (l, v) -> BreakdownRow(l, v) }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AppColors.Border))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(totalLabel, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text(totalValue, style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** Figma EmptyState: 120dp sage circle with a 56dp icon, Title/M, Body/M muted, padding 32. */
@Composable
fun EmptyState(icon: AppIcon, title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(120.dp).clip(CircleShape).background(AppColors.Mint), contentAlignment = Alignment.Center) {
            AppIconView(icon, size = 56.dp, tint = AppColors.Gold, strokeWidth = 1.5f)
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2), textAlign = TextAlign.Center)
    }
}

/** The 104dp illustration used on Scanning / Error / Offline / Invalid invite screens. */
@Composable
fun StateIllustration(icon: AppIcon, tint: Color, ink: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(104.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
        AppIconView(icon, size = 48.dp, tint = ink, strokeWidth = 1.75f)
    }
}

/** Figma labelled Field: caption label above, input below (the input itself is [AppField]). */
@Composable
fun LabeledField(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        content()
    }
}

enum class AppTab { Home, Groups, History, Settings }

/** Starts a new bill from anywhere (the tab bar's centre button). Provided by AppRoot. */
val LocalScanAction = androidx.compose.runtime.compositionLocalOf<() -> Unit> { {} }

/** Split tab bar: white sheet with rounded top, 2 tabs each side and a lime scan button in the middle. */
@Composable
fun AppTabBar(selected: AppTab, onSelect: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    val tabs = listOf(
        Triple(AppTab.Home, AppIcon.Home, tr("الرئيسية", "Home")),
        Triple(AppTab.Groups, AppIcon.Users, tr("الجروبات", "Groups")),
        Triple(AppTab.History, AppIcon.Clock, tr("السجل", "History")),
        Triple(AppTab.Settings, AppIcon.Sliders, tr("حسابي", "Account")),
    )
    val onScan = LocalScanAction.current
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(top = 26.dp).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(AppColors.Card)
                // White sheet runs under the system navigation bar; only its content is inset.
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, (tab, icon, label) ->
                if (i == 2) Box(Modifier.width(64.dp))
                val active = tab == selected
                val c = if (active) AppColors.Gold else AppColors.Text2
                Column(
                    Modifier.width(68.dp).clip(RoundedCornerShape(12.dp)).clickable { onSelect(tab) }.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AppIconView(icon, size = 22.dp, tint = c)
                    Text(label, style = MaterialTheme.typography.bodySmall.copy(color = c, fontWeight = if (active) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium))
                }
            }
        }
        Box(
            Modifier.align(Alignment.TopCenter).size(60.dp).clip(CircleShape).background(AppColors.Action).clickable(onClick = onScan),
            contentAlignment = Alignment.Center,
        ) { AppIconView(AppIcon.Camera, size = 26.dp, tint = AppColors.OnAction) }
    }
}
