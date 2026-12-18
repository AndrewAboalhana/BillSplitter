/**
 * Motion
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Loading illustration: the 104dp state circle breathes while a soft ring expands and fades out around it. */
@Composable
fun PulsingIllustration(icon: AppIcon, tint: Color, ink: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val ringScale by transition.animateFloat(
        1f, 1.4f, infiniteRepeatable(tween(1500, easing = LinearOutSlowInEasing), RepeatMode.Restart), label = "ringScale",
    )
    val ringAlpha by transition.animateFloat(
        0.5f, 0f, infiniteRepeatable(tween(1500, easing = LinearOutSlowInEasing), RepeatMode.Restart), label = "ringAlpha",
    )
    val breathe by transition.animateFloat(
        0.95f, 1.04f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe",
    )
    Box(modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(104.dp).graphicsLayer { scaleX = ringScale; scaleY = ringScale; alpha = ringAlpha }.clip(CircleShape).background(tint),
        )
        StateIllustration(icon, tint, ink, Modifier.graphicsLayer { scaleX = breathe; scaleY = breathe })
    }
}

/** Gentle fade in/out; give each row a different [offsetMs] so a list lights up one after another. */
@Composable
fun Modifier.breathing(offsetMs: Int = 0): Modifier {
    val transition = rememberInfiniteTransition(label = "breathing")
    val a by transition.animateFloat(
        0.45f, 1f,
        infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse, initialStartOffset = StartOffset(offsetMs)),
        label = "alpha",
    )
    return this.graphicsLayer { alpha = a }
}
