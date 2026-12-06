package com.billsplitter.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp

private const val TOP = "M28 12H68A4 4 0 0 1 72 16V35L24 55V16A4 4 0 0 1 28 12Z"
private const val BOTTOM = "M24 58L72 38V78L66 83L60 78L54 83L48 78L42 83L36 78L30 83L24 78Z"

/**
 * The brand mark: a receipt split diagonally. Apricot = the part that was ordered, green = the part that got split.
 * Source of truth: design canvas "الهوية الجديدة" (viewBox 96x96). Same paths are in the Android launcher icon and iOS AppIcon.
 *
 * @param bottom colour of the lower half; defaults to the theme primary.
 * @param ink colour of the receipt lines; defaults to white (light) / charcoal (dark).
 */
@Composable
fun AppLogo(size: Dp, modifier: Modifier = Modifier, bottom: Color = AppColors.Gold, ink: Color = AppColors.LogoInk) {
    val top = remember { PathParser().parsePathString(TOP).toPath() }
    val low = remember { PathParser().parsePathString(BOTTOM).toPath() }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 96f
        scale(k, k, pivot = Offset.Zero) {
            drawPath(top, AppColors.Accent)
            drawPath(low, bottom)
            val st = 3f
            val a = 0.9f
            drawLine(ink, Offset(32f, 22f), Offset(56f, 22f), strokeWidth = st, cap = StrokeCap.Round, alpha = a)
            drawLine(ink, Offset(32f, 29f), Offset(46f, 29f), strokeWidth = st, cap = StrokeCap.Round, alpha = a)
            drawLine(ink, Offset(32f, 68f), Offset(52f, 68f), strokeWidth = st, cap = StrokeCap.Round, alpha = a)
        }
    }
}
