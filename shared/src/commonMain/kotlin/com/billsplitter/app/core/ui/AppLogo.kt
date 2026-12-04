package com.billsplitter.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

/** The brand mark: a receipt split in two with a coin. Mirrors design Figma "LogoMark" (viewBox 64x72). */
@Composable
fun AppLogo(height: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.height(height).aspectRatio(64f / 72f)) {
        val s = size.height / 72f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val body = Path().apply {
            moveTo(8 * s, 4 * s); lineTo(56 * s, 4 * s); lineTo(60 * s, 8 * s); lineTo(60 * s, 68 * s)
            var x = 60f; var down = true
            repeat(8) { x -= 7f; lineTo(x * s, (if (down) 64f else 68f) * s); down = !down }
            lineTo(4 * s, 8 * s); lineTo(8 * s, 4 * s); close()
        }
        drawPath(body, AppColors.Gold)
        val dark = AppColors.Bg
        drawLine(dark, o(32f, 14f), o(32f, 50f), strokeWidth = 3 * s, cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f * s, 6f * s)))
        listOf(14f to 12f, 14f to 9f, 14f to 12f, 38f to 12f, 41f to 9f, 38f to 12f).forEachIndexed { i, (x, w) ->
            val y = listOf(18f, 27f, 36f)[i % 3]
            drawRoundRect(dark, o(x, y), Size(w * s, 3.5f * s), CornerRadius(1.75f * s))
        }
        drawCircle(dark, 5 * s, o(32f, 54f))
        val st = Stroke(1.4f * s, cap = StrokeCap.Round)
        drawLine(AppColors.Gold2, o(32f, 51.5f), o(32f, 56.5f), strokeWidth = st.width, cap = StrokeCap.Round)
        drawLine(AppColors.Gold2, o(30f, 53f), o(34f, 53f), strokeWidth = st.width, cap = StrokeCap.Round)
        drawLine(AppColors.Gold2, o(30f, 55f), o(34f, 55f), strokeWidth = st.width, cap = StrokeCap.Round)
    }
}
