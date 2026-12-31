/**
 * WidgetArt — the catalogue's pictures as bitmaps (a widget can only show bitmaps), on their tinted tile.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.PathParser
import com.billsplitter.app.feature.household.domain.model.ArtShape

internal object WidgetArt {
    /** [w] x [h] px. [tile] = tinted rounded ground behind the picture. [tick] = the empty circle to press. */
    fun draw(shapes: List<ArtShape>, tint: String, w: Int, h: Int, density: Float, tile: Boolean, tick: Boolean, rtl: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(bmp); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val ground = runCatching { Color.parseColor(tint) }.getOrDefault(0xFFE2AE6C.toInt()); val min = minOf(w, h).toFloat()
        if (tile) {
            p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), ColorUtils.setAlphaComponent(ground, 0x59), ColorUtils.setAlphaComponent(ground, 0x2B), Shader.TileMode.CLAMP)
            val r = minOf(min * 0.3f, 20 * density); c.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), r, r, p); p.shader = null
        }
        val side = if (tile) min * 0.7f else min
        c.save(); c.translate((w - side) / 2, (h - side) / 2); c.scale(side / 64f, side / 64f)
        for (s in shapes) {
            val path = runCatching { PathParser.createPathFromPathData(s.path) }.getOrNull() ?: continue
            if (s.evenOdd) path.fillType = Path.FillType.EVEN_ODD
            if (s.fill.isNotEmpty()) { p.reset(); p.isAntiAlias = true; p.color = colour(s.fill, s.alpha); c.drawPath(path, p) }
            if (s.stroke.isNotEmpty()) {
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.color = colour(s.stroke, s.alpha); p.strokeWidth = s.strokeWidth
                if (s.round) { p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND }
                if (s.dash.size >= 2) p.pathEffect = DashPathEffect(s.dash.toFloatArray(), 0f)
                c.drawPath(path, p)
            }
        }
        c.restore()
        if (tick) {
            val r = 9 * density; val x = if (rtl) w - r - 5 * density else r + 5 * density; val y = r + 5 * density
            p.reset(); p.isAntiAlias = true; p.color = Color.WHITE; c.drawCircle(x, y, r, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f * density; p.color = 0xFF10201A.toInt(); c.drawCircle(x, y, r, p)
        }
        return bmp
    }

    private fun colour(hex: String, alpha: Float) = ColorUtils.setAlphaComponent(runCatching { Color.parseColor(hex) }.getOrDefault(Color.GRAY), (alpha * 255).toInt().coerceIn(0, 255))
}
