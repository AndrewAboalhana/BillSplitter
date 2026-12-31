/**
 * SplitKit
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Split design kit (canvas "Split — New Identity", https://claude.ai/artifact/EKaiMNPPCNW74htA7ab9Km).
 * Cards: white, radius 22, padding 16, no border on light. Pills: 54dp, radius 999. Chips: 12sp semibold, tinted.
 */

/** White list/section card (radius 22). Rows inside are separated with [RowDivider]. */
@Composable
fun SplitCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    gap: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.fillMaxWidth().animateContentSize(androidx.compose.animation.core.spring(stiffness = 500f)).clip(shape).background(AppColors.Card).border(BorderStroke(1.dp, AppColors.CardBorder), shape).padding(padding),
        verticalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

@Composable
fun RowDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(AppColors.Border.copy(alpha = 0.6f)))
}

enum class ChipKind { Owed, Owe, Neutral, Lime }

/** Small tinted status chip: teal = owed to you, coral = you owe, grey = settled/neutral, lime = highlight. */
@Composable
fun StatusChip(text: String, kind: ChipKind, modifier: Modifier = Modifier) {
    val (bg, ink) = when (kind) {
        ChipKind.Owed -> AppColors.Mint to AppColors.OnMint
        ChipKind.Owe -> AppColors.Peach to AppColors.OnPeach
        ChipKind.Neutral -> AppColors.Bg3 to AppColors.Text2
        ChipKind.Lime -> AppColors.Action to AppColors.OnAction
    }
    Text(
        text,
        style = MaterialTheme.typography.bodySmall.copy(color = ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
        maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(999.dp)).background(bg).padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

/** Rounded square icon tile (canvas: 34–52dp, radius ~1/3). */
@Composable
fun IconTile(icon: AppIcon, bg: Color, ink: Color, size: Dp = 48.dp, iconSize: Dp = 22.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(RoundedCornerShape(size / 3)).background(bg), contentAlignment = Alignment.Center) {
        AppIconView(icon, size = iconSize, tint = ink)
    }
}

enum class PillStyle { Lime, Forest, Ghost, Danger }

/** 54dp pill button with optional leading icon. Lime = primary, Forest = strong secondary, Ghost = outlined white. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Lime,
    icon: AppIcon? = null,
    enabled: Boolean = true,
) {
    val (bg, ink) = when (style) {
        PillStyle.Lime -> AppColors.Action to AppColors.OnAction
        PillStyle.Forest -> AppColors.Hero to AppColors.OnHero
        PillStyle.Ghost -> AppColors.Card to AppColors.Gold
        PillStyle.Danger -> AppColors.Peach to AppColors.OnPeach
    }
    val shape = RoundedCornerShape(999.dp)
    val src = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Row(
        modifier.pressScale(src).height(54.dp).clip(shape).background(bg.copy(alpha = if (enabled) 1f else 0.45f))
            .then(if (style == PillStyle.Ghost) Modifier.border(BorderStroke(1.5.dp, AppColors.Border), shape) else Modifier)
            .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), enabled = enabled, onClick = onClick).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) AppIconView(icon, size = 20.dp, tint = ink)
        Text(text, style = MaterialTheme.typography.labelLarge.copy(color = ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp), maxLines = 1)
    }
}

/** Centred text link (e.g. "Enter items manually"). */
@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = AppColors.Gold) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(color = color, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
    )
}

enum class StripKind { Success, Warning, Error, Info }

/** Tinted one-line strip (canvas: mint "found N items", amber "value is 0", coral error). */
@Composable
fun InfoStrip(text: String, kind: StripKind, modifier: Modifier = Modifier, icon: AppIcon? = null) {
    val (bg, ink) = when (kind) {
        StripKind.Success -> AppColors.Mint to AppColors.OnMint
        StripKind.Warning -> (if (AppColors.isDark) Color(0xFF3A3215) else Color(0xFFFBF3D6)) to (if (AppColors.isDark) Color(0xFFF1D98A) else Color(0xFF6B5310))
        StripKind.Error -> AppColors.Peach to AppColors.OnPeach
        StripKind.Info -> AppColors.Sky to AppColors.Blue
    }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) AppIconView(icon, size = 16.dp, tint = ink)
        Text(text, style = MaterialTheme.typography.bodySmall.copy(color = ink, fontWeight = FontWeight.Medium, lineHeight = 19.sp), modifier = Modifier.weight(1f))
    }
}

/** Label + value line used inside the forest hero (breakdown). */
@Composable
fun HeroLine(label: String, value: String, highlight: Boolean = false) {
    val c = if (highlight) AppColors.Action else AppColors.OnHero
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = c.copy(alpha = if (highlight) 1f else 0.75f)), modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(color = c))
    }
}

/** Two small stat tiles on the hero ("You are owed" / "You owe"). */
@Composable
fun HeroStat(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(AppColors.OnHero.copy(alpha = 0.07f)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f)))
        Text(value, style = MaterialTheme.typography.titleMedium.copy(color = valueColor, fontWeight = FontWeight.Bold))
    }
}

/** Camera viewfinder mock: forest panel, tilted receipt sketch, lime frame. */
@Composable
fun Viewfinder(modifier: Modifier = Modifier, height: Dp = 300.dp, caption: String? = null) {
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(28.dp)).background(AppColors.Hero), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(170.dp).height(height * 0.72f).rotate(-4f).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.92f)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            listOf(0.6f to 10, 0.9f to 7, 0.8f to 7, 0.85f to 7, 0.7f to 7).forEachIndexed { i, (w, h) ->
                Box(Modifier.fillMaxWidth(w).height(h.dp).clip(RoundedCornerShape(5.dp)).background(Color(if (i == 0) 0xFFDDE2D9 else 0xFFEEF0EB)))
            }
        }
        Box(Modifier.padding(horizontal = 56.dp, vertical = 28.dp).fillMaxWidth().height(height - 56.dp).border(BorderStroke(3.dp, AppColors.Action), RoundedCornerShape(22.dp)))
        if (caption != null) {
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnAction, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp).clip(RoundedCornerShape(999.dp)).background(AppColors.Action).padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}

/** Round step indicator used on the scanning screen. */
@Composable
fun StepDot(state: Int) {
    // 2 = done, 1 = in progress (spinning arc), 0 = waiting. Crossfades between states.
    androidx.compose.animation.Crossfade(state, label = "step") { st ->
        when (st) {
            2 -> Box(Modifier.size(28.dp).clip(CircleShape).background(AppColors.Action), contentAlignment = Alignment.Center) { AppIconView(AppIcon.Check, size = 16.dp, tint = AppColors.OnAction) }
            1 -> {
                val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "spin")
                val a by t.animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearEasing)), label = "a")
                val lime = AppColors.Action
                val ring = AppColors.OnHero.copy(alpha = 0.2f)
                androidx.compose.foundation.Canvas(Modifier.size(28.dp)) {
                    val w = 3.dp.toPx()
                    drawCircle(ring, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
                    drawArc(lime, a, 100f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
            }
            else -> Box(Modifier.size(28.dp).clip(CircleShape).border(BorderStroke(2.dp, AppColors.OnHero.copy(alpha = 0.3f)), CircleShape))
        }
    }

}

/** A row inside a [SplitCard] list: leading content, title + caption, trailing amount (optionally coloured). */
@Composable
fun ListRow(
    title: String,
    caption: String?,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: String? = null,
    trailingColor: Color = AppColors.Text,
    trailingCaption: String? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            if (!caption.isNullOrEmpty()) Text(caption, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        if (trailing != null) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (trailingCaption != null) Text(trailingCaption, style = MaterialTheme.typography.bodySmall.copy(color = trailingColor, fontSize = 11.sp))
                Text(trailing, style = MaterialTheme.typography.titleMedium.copy(color = trailingColor, fontWeight = FontWeight.Bold))
            }
        }
        trailingContent?.invoke()
    }
}

/** Forest square "+" next to an input (canvas People / Group manage). */
@Composable
fun SquareAddButton(onClick: () -> Unit, size: Dp = 54.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(16.dp)).background(AppColors.Hero).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        AppIconView(AppIcon.Plus, size = 22.dp, tint = AppColors.Action)
    }
}

/** Canvas segmented control: grey track, white selected pill ([dark] = on a forest surface: lime selected pill). */
@Composable
fun SegmentedControl(options: List<String>, selected: Int, modifier: Modifier = Modifier, dark: Boolean = false, onSelect: (Int) -> Unit) {
    Row(modifier.clip(RoundedCornerShape(999.dp)).background(if (dark) AppColors.OnHero.copy(alpha = 0.1f) else AppColors.Bg3).padding(4.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Text(
                o,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = when { on && dark -> AppColors.OnAction; on -> AppColors.Text; dark -> AppColors.OnHero.copy(alpha = 0.7f); else -> AppColors.Text2 },
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, fontSize = 13.sp,
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(999.dp))
                    .background(if (on) (if (dark) AppColors.Action else AppColors.Card) else Color.Transparent)
                    .clickable { onSelect(i) }.padding(vertical = 9.dp),
            )
        }
    }
}

/** "New" / "Beta" text for a feature flag, set from the dashboard; null = no label. Provided by AppRoot. */
val LocalFeatureTag = androidx.compose.runtime.staticCompositionLocalOf<(flag: String) -> String?> { { null } }

/** Settings row: icon tile, title + caption, optional [tag], chevron. */
@Composable
fun SettingsRow(icon: AppIcon, title: String, caption: String? = null, tag: String? = null, onClick: () -> Unit) {
    ListRow(
        title = title, caption = caption,
        leading = { IconTile(icon, AppColors.Bg3, AppColors.Gold, size = 38.dp, iconSize = 19.dp) },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tag != null) StatusChip(tag, ChipKind.Lime)
                AppIconView(AppIcon.ChevronLeft, size = 16.dp, tint = AppColors.Text2)
            }
        },
        onClick = onClick,
    )
}
