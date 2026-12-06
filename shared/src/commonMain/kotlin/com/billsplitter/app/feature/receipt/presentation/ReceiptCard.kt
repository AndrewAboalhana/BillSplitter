package com.billsplitter.app.feature.receipt.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptFont
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMotion
import com.billsplitter.app.feature.receipt.domain.model.ReceiptPaper
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStamp
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme

/**
 * The themed receipt (Figma R1–R3, R5 preview, R6 styles, R9 motion). Changing [playKey] replays the motion.
 * The caller records this composable into a graphics layer to share it as a PNG, so the background is part of the card.
 */
@Composable
fun ReceiptCard(
    data: ReceiptData,
    theme: ReceiptTheme,
    caption: String,
    watermark: Boolean,
    modifier: Modifier = Modifier,
    style: ReceiptStyle = ReceiptStyle.Default,
    playKey: Int = 0,
) {
    val paper = Color(theme.paper)
    val ink = Color(theme.ink)
    val accent = Color(theme.accent)
    val family = when (style.font) {
        ReceiptFont.Default -> FontFamily.Default
        ReceiptFont.Serif -> FontFamily.Serif
        ReceiptFont.Mono -> FontFamily.Monospace
    }
    fun TextStyle.f() = copy(fontFamily = family)

    // R9: paper drop + stamp pop (spring) and confetti drift. Final values are the resting state, so a capture is always complete.
    val drop = remember { Animatable(1f) }
    val stampScale = remember { Animatable(1f) }
    val confetti = remember { Animatable(1f) }
    LaunchedEffect(playKey, style.motion) {
        if (style.motion == ReceiptMotion.None) { drop.snapTo(1f); stampScale.snapTo(1f); confetti.snapTo(1f); return@LaunchedEffect }
        drop.snapTo(0f); stampScale.snapTo(if (style.stamp == ReceiptStamp.None) 1f else 3f); confetti.snapTo(0f)
        drop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        stampScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        if (style.motion == ReceiptMotion.Confetti) confetti.animateTo(1f, tween(1400))
    }

    val bg: Brush? = when (style.background) {
        ReceiptBackground.None -> null
        ReceiptBackground.Soft -> Brush.verticalGradient(listOf(accent.copy(alpha = 0.18f), accent.copy(alpha = 0.04f)))
        ReceiptBackground.Bold -> Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.55f)))
    }
    val outerPad = if (bg != null) 20.dp else 0.dp

    Box(
        modifier.fillMaxWidth().let { if (bg != null) it.clip(RoundedCornerShape(28.dp)).background(bg) else it }.padding(outerPad),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.fillMaxWidth()
                .graphicsLayer { translationY = -(1f - drop.value) * 120f; alpha = 0.2f + 0.8f * drop.value }
                .clip(RoundedCornerShape(20.dp)).background(paper)
                .drawBehind {
                    when (style.paper) {
                        ReceiptPaper.Plain -> Unit
                        ReceiptPaper.Lined -> { var y = 28.dp.toPx(); while (y < size.height) { drawLine(ink.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), 1f); y += 28.dp.toPx() } }
                        ReceiptPaper.Grid -> {
                            var y = 24.dp.toPx(); while (y < size.height) { drawLine(ink.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f); y += 24.dp.toPx() }
                            var x = 24.dp.toPx(); while (x < size.width) { drawLine(ink.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f); x += 24.dp.toPx() }
                        }
                    }
                }
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (theme.emojis.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    theme.emojis.forEachIndexed { i, e ->
                        // Confetti: each emoji drifts up into place at a slightly different pace.
                        val t = if (style.motion == ReceiptMotion.Confetti) (confetti.value * (1f + i * 0.15f)).coerceAtMost(1f) else 1f
                        Text(e, fontSize = 26.sp, modifier = Modifier.graphicsLayer { translationY = (1f - t) * 60f; alpha = t })
                    }
                }
            }
            Text("🧾 قسّم الحساب", style = MaterialTheme.typography.titleMedium.copy(color = ink, fontWeight = FontWeight.Bold).f())
            Dash(ink)
            data.lines.forEach { l ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(l.name, style = MaterialTheme.typography.bodyMedium.copy(color = ink).f())
                    Text("${l.amount} ${data.currency}", style = MaterialTheme.typography.bodyMedium.copy(color = ink).f())
                }
            }
            Dash(ink)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الإجمالي", style = MaterialTheme.typography.titleMedium.copy(color = ink, fontWeight = FontWeight.Bold).f())
                Text("${data.total} ${data.currency}", style = MaterialTheme.typography.titleMedium.copy(color = accent, fontWeight = FontWeight.Bold).f())
            }
            if (caption.isNotBlank()) Text(caption, style = MaterialTheme.typography.bodyMedium.copy(color = ink, textAlign = TextAlign.Center).f())
            if (style.stamp != ReceiptStamp.None) {
                val stampMod = Modifier.padding(top = 4.dp).scale(stampScale.value).rotate(-8f).let {
                    when (style.stamp) {
                        ReceiptStamp.Round -> it.border(2.dp, accent, CircleShape).padding(horizontal = 18.dp, vertical = 14.dp)
                        ReceiptStamp.Box -> it.border(2.dp, accent, RoundedCornerShape(6.dp)).padding(horizontal = 12.dp, vertical = 6.dp)
                        else -> it
                    }
                }
                Text(theme.stamp, modifier = stampMod, style = MaterialTheme.typography.titleMedium.copy(color = accent, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center).f())
            }
            if (watermark) Text("اتقسم بتطبيق قسّم الحساب", style = MaterialTheme.typography.labelSmall.copy(color = ink.copy(alpha = 0.5f)).f())
        }
    }
}

@Composable
private fun Dash(ink: Color) {
    Box(Modifier.fillMaxWidth().height(1.dp).drawBehind {
        drawLine(ink.copy(alpha = 0.4f), Offset(0f, 0f), Offset(size.width, 0f), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
    })
}
