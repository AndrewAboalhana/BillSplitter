/**
 * AppLogo
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp

private const val LEFT = "M33 19H53L49 31L57 43L49 55L57 67L49 79L45 87L39 83L33 87L27 83V25Q27 19 33 19Z"
private const val RIGHT = "M59 25H79Q85 25 85 31V89L77 93L69 89L61 93L55 85L63 73L55 61L63 49L55 37Z"
private const val LINES = "M34 37H45M34 47H42M69 55H78M67 65H78"

/**
 * Split brand mark: a receipt torn lengthwise into two halves (design canvas "Split — New Identity", viewBox 112).
 * Same paths are in the Android launcher icon and store-assets/app-icon.svg (iOS AppIcon).
 *
 * @param background tile colour; null draws the halves without a tile.
 */
@Composable
fun AppLogo(
    size: Dp,
    modifier: Modifier = Modifier,
    background: Color? = Color(0xFF0F3D2E),
    left: Color = Color(0xFFC6F24E),
    right: Color = Color(0xFFF1F3EE),
) {
    val l = remember { PathParser().parsePathString(LEFT).toPath() }
    val r = remember { PathParser().parsePathString(RIGHT).toPath() }
    val lines = remember { PathParser().parsePathString(LINES).toPath() }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 112f
        scale(k, k, pivot = Offset.Zero) {
            if (background != null) drawRoundRect(background, size = androidx.compose.ui.geometry.Size(112f, 112f), cornerRadius = CornerRadius(30f, 30f))
            drawPath(l, left)
            drawPath(r, right)
            drawPath(lines, background ?: Color(0xFF0F3D2E), style = Stroke(width = 4f, cap = StrokeCap.Round))
        }
    }
}
