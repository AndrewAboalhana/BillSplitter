/**
 * Loaders — the app's motion kit for waiting states and touch feedback.
 *
 * - [SplitLoader]: brand loader (replaces the old pulsing receipt). Lime logo tile that gently bobs and breathes,
 *   a soft lime halo, three forest dots bouncing in sequence, and the label.
 * - [Modifier.shimmer] + [SkeletonBox]: grey placeholder blocks with a light sweep, for screens whose layout is known
 *   while data loads (group detail, lists) — content appears in place instead of jumping.
 * - [GroupTilesSkeleton]: Home groups row placeholder.
 * - [GroupDetailSkeleton]: hero + member strip + expense rows placeholder for the group screen.
 * - [ScanOrbit]: scanning-screen centrepiece — rotating lime arc, a scan line sweeping over the logo, breathing discs.
 * - [Modifier.pressScale]: buttons/cards shrink to 96% while pressed (spring back).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.i18n.tr

@Composable
fun SplitLoader(label: String = tr("جاري التحميل...", "Loading..."), modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "loader")
    val bob by t.animateFloat(0f, -8f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    val halo by t.animateFloat(0.85f, 1.15f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "halo")
    Column(
        modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(96.dp).graphicsLayer { scaleX = halo; scaleY = halo; alpha = 0.35f }.clip(CircleShape).background(AppColors.Action))
            Box(Modifier.graphicsLayer { translationY = bob.dp.toPx() }) {
                AppLogo(60.dp, background = AppColors.Action, left = AppColors.OnAction, right = Color(0xFF1F8A70))
            }
        }
        BouncingDots()
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
    }
}

/** Three forest dots hopping one after another. */
@Composable
fun BouncingDots(color: Color = AppColors.Hero, dot: Dp = 8.dp) {
    val t = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            val y by t.animateFloat(
                0f, -7f,
                infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse, StartOffset(i * 130)),
                label = "dot$i",
            )
            Box(Modifier.graphicsLayer { translationY = y.dp.toPx() }.size(dot).clip(CircleShape).background(color))
        }
    }
}

/** Light sweep across a placeholder block. */
@Composable
fun Modifier.shimmer(): Modifier {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "x")
    val base = AppColors.Bg3
    val sweep = Color.White.copy(alpha = if (AppColors.isDark) 0.07f else 0.55f)
    return this.drawWithContent {
        drawRect(base)
        val w = size.width
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, sweep, Color.Transparent),
                start = Offset(w * x - w * 0.4f, 0f), end = Offset(w * x, size.height),
            ),
        )
    }
}

@Composable
fun SkeletonBox(width: Dp? = null, height: Dp, radius: Dp = 12.dp, modifier: Modifier = Modifier) {
    val m = if (width != null) modifier.width(width) else modifier.fillMaxWidth()
    Box(m.height(height).clip(RoundedCornerShape(radius)).shimmer())
}

/** Home "Your groups" placeholder: section title and three tiles. */
@Composable
fun GroupTilesSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SkeletonBox(96.dp, 18.dp, 9.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(3) { SkeletonBox(height = 108.dp, radius = 20.dp, modifier = Modifier.weight(1f)) }
        }
    }
}

/** Group screen placeholder: hero card, member strip, three expense rows. */
@Composable
fun GroupDetailSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SkeletonBox(height = 168.dp, radius = 28.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            repeat(4) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SkeletonBox(48.dp, 48.dp, 24.dp); SkeletonBox(44.dp, 10.dp, 5.dp)
            } }
        }
        SkeletonBox(120.dp, 16.dp, 8.dp)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(AppColors.Card).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(3) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBox(40.dp, 40.dp, 14.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { SkeletonBox(height = 12.dp, radius = 6.dp); SkeletonBox(90.dp, 10.dp, 5.dp) }
                    SkeletonBox(50.dp, 14.dp, 7.dp)
                }
            }
        }
    }
}

/** Scanning centrepiece: breathing discs, rotating lime arc, scan line sweeping over the logo. */
@Composable
fun ScanOrbit(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "orbit")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "angle")
    val sweep by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sweep")
    val outer by t.animateFloat(0.92f, 1.06f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "outer")
    val accent = AppColors.Accent
    val lime = AppColors.Action
    Box(modifier.size(200.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().graphicsLayer { scaleX = outer; scaleY = outer }.clip(CircleShape).background(accent.copy(alpha = 0.3f)))
        Box(Modifier.size(140.dp).clip(CircleShape).background(accent.copy(alpha = 0.6f)))
        Canvas(Modifier.size(170.dp)) {
            drawArc(lime, startAngle = angle, sweepAngle = 70f, useCenter = false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            drawArc(lime.copy(alpha = 0.35f), startAngle = angle + 180f, sweepAngle = 30f, useCenter = false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
        }
        Box(Modifier.size(80.dp).clip(RoundedCornerShape(24.dp))) {
            AppLogo(80.dp, background = lime, left = AppColors.OnAction, right = accent)
            // Scan line moving up and down over the logo.
            Box(Modifier.fillMaxWidth().height(3.dp).graphicsLayer { translationY = sweep * 77.dp.toPx() }.background(Color.White.copy(alpha = 0.85f)))
        }
    }
}

/** Shrinks to 96% while pressed; pass the same [source] to the clickable. */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.6f, stiffness = 700f), label = "press")
    return this.graphicsLayer { scaleX = s; scaleY = s }
}
