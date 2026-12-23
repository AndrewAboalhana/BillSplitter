/**
 * RecapArt — the drawing kit of «قسمتك»: moving foil, digits torn like the logo, the receipt character, the 12 month
 * stamps, and the "record as a 1080×1920 story" modifier.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.billsplitter.app.core.ui.RecapColors
import kotlin.math.min

// ───────────────────────── motion ─────────────────────────

/** 0 → 1 → 0 forever, eased (one full round trip = [periodMs]). Read it inside draw / graphicsLayer lambdas only. */
@Composable
internal fun rememberSway(periodMs: Int): State<Float> =
    rememberInfiniteTransition(label = "sway").animateFloat(0f, 1f, infiniteRepeatable(tween(periodMs / 2, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sway")

/** 0 → 1 linear, restarting. */
@Composable
internal fun rememberLoop(periodMs: Int): State<Float> =
    rememberInfiniteTransition(label = "loop").animateFloat(0f, 1f, infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart), label = "loop")

// ───────────────────────── foil ─────────────────────────

internal fun foilBrush(size: Size, phase: Float): Brush {
    // 115° sheen, about one full set of colours over 2.2 widths; one period slides past per loop.
    val len = maxOf(size.width, size.height * 0.6f) * 2.2f
    val v = Offset(len * 0.906f, len * 0.423f)
    val start = Offset(-phase * len / 0.906f, 0f)
    return Brush.linearGradient(RecapColors.Foil, start = start, end = start + v, tileMode = TileMode.Repeated)
}

internal fun Modifier.foil(phase: State<Float>): Modifier = drawBehind { drawRect(foilBrush(size, phase.value)) }

/** Paints the content's own shape (text) with foil. */
internal fun Modifier.foilMask(phase: State<Float>): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        drawRect(foilBrush(size, phase.value), blendMode = BlendMode.SrcIn)
    }

// ───────────────────────── text ─────────────────────────

/** Board text: sizes are canvas pixels (390-wide board), so the user's font scale never breaks a poster layout. */
@Composable
internal fun BoardText(
    text: String,
    size: Float,
    color: Color,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Bold,
    lineHeight: Float = 1.25f,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    val sp = with(LocalDensity.current) { size.dp.toSp() }
    Text(
        text, modifier = modifier, textAlign = align, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyMedium.copy(color = color, fontSize = sp, fontWeight = weight, lineHeight = sp * lineHeight, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)),
    )
}

/** Shrinks a poster word that is longer than the design assumed. [chars] = Arabic letters that fit; Latin ones are wider. */
internal fun fitSize(text: String, base: Float, chars: Int, min: Float = 26f): Float {
    val fit = if (text.any { it in 'a'..'z' }) chars * 0.8f else chars.toFloat()
    return if (text.length <= fit) base else maxOf(base * fit / text.length, min)
}

@Composable
private fun digitStyle(size: Float, color: Color): TextStyle {
    val sp = with(LocalDensity.current) { size.dp.toSp() }
    return MaterialTheme.typography.bodyMedium.copy(
        color = color, fontSize = sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, letterSpacing = 0.07.em, lineHeight = sp * 0.98f,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
}

/** The year on two rows, filling its box width. [foil] paints it; [extrude] adds the 3-D side (canvas WrapP1). */
@Composable
internal fun BigDigits(rows: Pair<String, String>, size: Float, color: Color, modifier: Modifier = Modifier, foil: State<Float>? = null, extrude: Int = 0) {
    // Latin digits are wider than Arabic ones in Readex.
    val s = if (rows.first.any { it in '0'..'9' }) size * 0.84f else size
    val text = "${rows.first}\n${rows.second}"
    val style = digitStyle(s, color)
    Box(modifier) {
        if (extrude > 0) {
            val measurer = rememberTextMeasurer()
            Canvas(Modifier.fillMaxSize()) {
                val l = measurer.measure(text, style, overflow = TextOverflow.Visible, softWrap = false, constraints = Constraints.fixedWidth(this.size.width.toInt()))
                for (k in extrude downTo 1) drawText(l, color = if (k == extrude) RecapColors.ExtrudeEdge else RecapColors.Extrude, topLeft = Offset(-k * density, k * density))
            }
        }
        Text(text, style = style, softWrap = false, overflow = TextOverflow.Visible, modifier = Modifier.fillMaxSize().then(if (foil != null) Modifier.foilMask(foil) else Modifier))
    }
}

// ───────────────────────── the tear ─────────────────────────

/** One side of a zigzag tear through the middle (the logo's motif). */
private class TearShape(private val right: Boolean, private val amp: Dp, private val step: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val a = amp.toPx(); val st = step.toPx(); val x = size.width / 2; val far = 60.dp.toPx()
        val p = Path()
        var y = -far; var k = 0
        p.moveTo(x - a, y)
        while (y <= size.height + far) { p.lineTo(x + if (k % 2 == 1) a else -a, y); y += st; k++ }
        val edge = if (right) size.width + far else -far
        p.lineTo(edge, size.height + far); p.lineTo(edge, -far); p.close()
        Outline.Generic(p)
    }
}

/** Draws [content] twice, clipped to each side of the tear, with the halves slowly drifting apart. */
@Composable
internal fun Torn(modifier: Modifier = Modifier, amp: Dp = 11.dp, step: Dp = 46.dp, drift: Float = 1f, periodMs: Int = 6000, content: @Composable BoxScope.() -> Unit) {
    val t = rememberSway(periodMs)
    val right = remember(amp, step) { TearShape(true, amp, step) }
    val left = remember(amp, step) { TearShape(false, amp, step) }
    Box(modifier) {
        listOf(right to 1f, left to -1f).forEach { (s, dir) ->
            Box(
                Modifier.matchParentSize().graphicsLayer {
                    val p = t.value
                    translationX = dir * (5f + 12f * p) * density * drift
                    translationY = -dir * 7f * p * density * drift
                    rotationZ = dir * (0.6f + 2f * p) * drift
                    shape = s; clip = true
                },
                content = content,
            )
        }
    }
}

// ───────────────────────── the receipt character (viewBox 320×348) ─────────────────────────

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()

private val limbPaths by lazy {
    listOf("M118 244L104 318H78", "M186 244L206 312L182 330", "M226 132C268 120 276 84 262 52", "M76 140C36 150 24 186 40 214").map(::path)
}
private val bodyPath by lazy { path("M72 48Q72 26 94 26H208Q230 26 230 48V246L210 262L190 246L170 262L150 246L130 262L110 246L90 262L72 246Z") }
private val smilePath by lazy { path("M118 134Q151 168 184 134") }
private val linePath by lazy { path("M104 196H162M104 218H140M186 196H200M178 218H200") }

internal fun DrawScope.drawReceiptGuy(body: Color, ink: Color, limb: Color, bill: Color) {
    val k = size.width / 320f
    scale(k, k, pivot = Offset.Zero) {
        limbPaths.forEach { drawPath(it, limb, style = Stroke(15f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        listOf(Triple(262f, 30f, -14f), Triple(284f, 58f, 12f), Triple(38f, 232f, -20f)).forEach { (x, y, r) ->
            translate(x, y) {
                rotate(r, pivot = Offset.Zero) {
                    drawRoundRect(bill, Offset(-34f, -19f), Size(68f, 38f), CornerRadius(7f))
                    drawCircle(ink, 9f, Offset.Zero, style = Stroke(4f))
                }
            }
        }
        drawPath(bodyPath, body)
        drawOval(ink, Offset(115f, 85f), Size(18f, 26f))
        drawOval(ink, Offset(169f, 85f), Size(18f, 26f))
        drawPath(smilePath, ink, style = Stroke(9f, cap = StrokeCap.Round))
        drawPath(linePath, ink, style = Stroke(8f, cap = StrokeCap.Round))
    }
}

// ───────────────────────── month stamps (viewBox 100×100) ─────────────────────────

private val crescent by lazy { path("M64 18A34 34 0 1 0 64 82A27 27 0 1 1 64 18Z") }
private val slip by lazy { path("M26 18H74V74L68 83L62 74L56 83L50 74L44 83L38 74L32 83L26 74Z") }
private val slipLines by lazy { path("M36 36H64M36 50H54") }
private val peak by lazy { path("M50 14L84 78H16Z") }
private val wave1 by lazy { path("M12 38Q25 24 38 38T64 38T90 38") }
private val wave2 by lazy { path("M12 62Q25 48 38 62T64 62T90 62") }
private val ticket by lazy { path("M18 26H82L70 50L82 74H18L30 50Z") }
private val flame by lazy { path("M50 14C76 40 80 54 74 68A27 27 0 0 1 26 68C20 54 24 40 50 14Z") }
private val flameCore by lazy { path("M50 50C62 62 62 78 50 80C38 78 38 62 50 50Z") }
private val center = Offset(50f, 50f)

/** One geometric stamp per [month] (1–12). */
internal fun DrawScope.drawStamp(month: Int, a: Color, b: Color) {
    val k = size.width / 100f
    scale(k, k, pivot = Offset.Zero) {
        when (month) {
            1 -> { drawCircle(a, 34f, center); drawArc(b, -90f, 90f, true, Offset(16f, 16f), Size(68f, 68f)) }
            2 -> { drawCircle(a, 25f, Offset(38f, 50f)); drawCircle(b, 25f, Offset(62f, 50f), alpha = 0.9f) }
            3 -> { drawPath(crescent, a); drawCircle(b, 9f, Offset(68f, 50f)) }
            4 -> { drawPath(slip, a); drawPath(slipLines, b, style = Stroke(6f, cap = StrokeCap.Round)) }
            5 -> repeat(6) { i -> rotate(i * 60f, center) { drawOval(if (i % 2 == 1) a else b, Offset(38f, 10f), Size(24f, 38f)) } }
            6 -> { drawPath(peak, a); drawCircle(b, 11f, Offset(50f, 56f)) }
            7 -> { drawCircle(b, 20f, center); repeat(8) { i -> rotate(i * 45f, center) { drawRoundRect(a, Offset(46f, 8f), Size(8f, 16f), CornerRadius(4f)) } } }
            8 -> { drawPath(wave1, a, style = Stroke(10f, cap = StrokeCap.Round)); drawPath(wave2, b, style = Stroke(10f, cap = StrokeCap.Round)) }
            9 -> {
                drawRoundRect(a, Offset(18f, 18f), Size(30f, 30f), CornerRadius(8f)); drawRoundRect(a, Offset(52f, 52f), Size(30f, 30f), CornerRadius(8f))
                drawCircle(b, 15f, Offset(67f, 33f)); drawCircle(b, 15f, Offset(33f, 67f))
            }
            10 -> { drawPath(ticket, a); drawCircle(b, 10f, center) }
            11 -> { drawPath(flame, a); drawPath(flameCore, b) }
            else -> { repeat(3) { i -> rotate(i * 60f, center) { drawRoundRect(a, Offset(45f, 12f), Size(10f, 76f), CornerRadius(5f)) } }; drawCircle(b, 12f, center) }
        }
    }
}

// ───────────────────────── share image ─────────────────────────

/**
 * Keeps [layer] holding this content centred on a 1080×1920 story in [ground]; what is on screen doesn't change.
 * [mark] = optional wordmark drawn at the bottom of the story (for pages that have none of their own).
 */
internal fun Modifier.recordStory(layer: GraphicsLayer, ground: Color, mark: TextLayoutResult? = null): Modifier = drawWithContent {
    val cw = size.width; val ch = size.height
    val w = 1080f; val h = 1920f
    val k = min(w * 0.84f / cw, h * (if (mark != null) 0.78f else 0.84f) / ch)
    layer.record(size = IntSize(w.toInt(), h.toInt())) {
        drawRect(ground, Offset.Zero, Size(w, h))
        withTransform({ translate((w - cw * k) / 2, (h - ch * k) / 2); scale(k, k, Offset.Zero) }) { this@drawWithContent.drawContent() }
        if (mark != null) drawText(mark, topLeft = Offset((w - mark.size.width) / 2, h - 150f))
    }
    drawContent()
}
