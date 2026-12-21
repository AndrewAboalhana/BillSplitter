/**
 * ReceiptCard — the themed receipt (canvas "استوديو الفاتورة" paper), shared by Studio, Memories and the PNG share.
 *
 * Anatomy, top → bottom (all colours from the [ReceiptTheme]: paper / ink / accent):
 * - torn zigzag top & bottom edges ([TornPaperShape]); paper texture per [ReceiptPaper] (lined / grid / vintage);
 * - optional swinging lanterns ([ReceiptMotion.Lanterns]) and the theme emojis;
 * - header: receipt mark + "split." (accent dot) · "#0742 · 7 DEC 26";
 * - title (shop / group) + meta line; dashed rule;
 * - one row per person: accent initial disc, bold name + their items, dotted leader, bold amount;
 * - summary rows (subtotal, service + VAT, delivery, discount) at 75% ink;
 * - full-bleed accent band "الإجمالي  659.24 ج.م";
 * - caption in quotes (italic), signature, InstaPay QR, barcode strip, watermark;
 * - the stamp floats over the people block, tilted −14° (text = double rounded border, round, square, none);
 * - stickers sit on the corners (outside the paper bounds a bit).
 * Motion: paper drop + stamp pop + confetti emojis (final values = resting state, so a capture is always complete).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.receipt.domain.model.APP_WATERMARK
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptFont
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMotion
import com.billsplitter.app.feature.receipt.domain.model.ReceiptPaper
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStamp
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme
import com.billsplitter.app.feature.receipt.domain.model.Signature
import com.billsplitter.app.generated.resources.Res
import com.billsplitter.app.generated.resources.amiri_bold
import com.billsplitter.app.generated.resources.amiri_regular
import com.billsplitter.app.generated.resources.arefruqaa_bold
import com.billsplitter.app.generated.resources.arefruqaa_regular
import com.billsplitter.app.generated.resources.lalezar_regular
import io.github.alexzhirkevich.qrose.options.solid
import org.jetbrains.compose.resources.Font

/** Paper with torn zigzag top and bottom edges (canvas receipt). */
class TornPaperShape(private val tooth: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val p = Path()
        val n = (size.width / (tooth * 2)).toInt().coerceAtLeast(4)
        val step = size.width / n
        p.moveTo(0f, tooth)
        for (i in 0 until n) { p.lineTo(i * step + step / 2, 0f); p.lineTo((i + 1) * step, tooth) }
        p.lineTo(size.width, size.height - tooth)
        for (i in n downTo 1) { p.lineTo(i * step - step / 2, size.height); p.lineTo((i - 1) * step, size.height - tooth) }
        p.close()
        return Outline.Generic(p)
    }
}

@Composable
fun ReceiptCard(
    data: ReceiptData,
    theme: ReceiptTheme,
    caption: String,
    watermark: Boolean,
    modifier: Modifier = Modifier,
    style: ReceiptStyle = ReceiptStyle.Default,
    playKey: Int = 0,
    /** Kept for callers; the photo is drawn by the Studio stage behind the receipt. */
    @Suppress("UNUSED_PARAMETER") photo: ImageBitmap? = null,
) {
    val paper = Color(theme.paper)
    val ink = Color(theme.ink)
    val accent = Color(theme.accent)
    // Real Arabic fonts (bundled): the system Serif/Monospace families have no Arabic glyphs.
    val amiri = FontFamily(Font(Res.font.amiri_regular, FontWeight.Normal), Font(Res.font.amiri_bold, FontWeight.Bold))
    val ruqaa = FontFamily(Font(Res.font.arefruqaa_regular, FontWeight.Normal), Font(Res.font.arefruqaa_bold, FontWeight.Bold))
    val display = FontFamily(Font(Res.font.lalezar_regular, FontWeight.Normal))
    val family = when (style.font) {
        ReceiptFont.Default -> null
        ReceiptFont.Classic -> amiri
        ReceiptFont.Ruqaa -> ruqaa
        ReceiptFont.Display -> display
    }
    fun t(size: TextUnit, color: Color = ink, weight: FontWeight = FontWeight.Normal, alpha: Float = 1f, italic: Boolean = false): TextStyle =
        TextStyle(fontSize = size, color = color.copy(alpha = color.alpha * alpha), fontWeight = weight, fontFamily = family, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal)

    val drop = remember { Animatable(1f) }
    val stampScale = remember { Animatable(1f) }
    val confetti = remember { Animatable(1f) }
    LaunchedEffect(playKey, style.motion) {
        if (style.motion == ReceiptMotion.None || style.motion == ReceiptMotion.Lanterns) { drop.snapTo(1f); stampScale.snapTo(1f); confetti.snapTo(1f); return@LaunchedEffect }
        drop.snapTo(0f); stampScale.snapTo(if (style.stamp == ReceiptStamp.None) 1f else 3f); confetti.snapTo(0f)
        drop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        stampScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        if (style.motion == ReceiptMotion.Confetti) confetti.animateTo(1f, tween(1400))
    }

    val pad = 18.dp
    Box(modifier.graphicsLayer { translationY = -(1f - drop.value) * 160f; alpha = 0.2f + 0.8f * drop.value }) {
        Column(
            Modifier.fillMaxWidth().clip(TornPaperShape(with(androidx.compose.ui.platform.LocalDensity.current) { 7.dp.toPx() })).background(paper)
                .drawBehind { paperTexture(style.paper, ink) }
                .padding(top = 20.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            if (style.motion == ReceiptMotion.Lanterns) Lanterns(accent)
            if (theme.emojis.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    theme.emojis.forEachIndexed { i, e ->
                        val k = if (style.motion == ReceiptMotion.Confetti) (confetti.value * (1f + i * 0.15f)).coerceAtMost(1f) else 1f
                        Text(e, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 5.dp).graphicsLayer { translationY = (1f - k) * 60f; alpha = k })
                    }
                }
            }
            // Header: mark + "split." · number
            Row(Modifier.fillMaxWidth().padding(horizontal = pad), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    SplitMark(accent, ink)
                    Text("split", style = t(14.sp, weight = FontWeight.Bold).copy(textDirection = TextDirection.Ltr, fontFamily = null))
                    Text(".", style = t(14.sp, color = accent, weight = FontWeight.Bold).copy(fontFamily = null), modifier = Modifier.offset(x = (-5).dp))
                }
                Spacer(Modifier.weight(1f))
                if (data.number.isNotBlank()) Text(data.number, style = t(9.sp, alpha = 0.6f).copy(fontFamily = null, textDirection = TextDirection.Ltr))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = pad), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(data.title.ifBlank { theme.label }, style = t(20.sp, weight = FontWeight.Bold), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (data.meta.isNotBlank()) Text(data.meta, style = t(10.sp, alpha = 0.6f), textAlign = TextAlign.Center)
            }
            DashedRule(ink, Modifier.padding(horizontal = pad))
            data.lines.forEachIndexed { i, l -> PersonRow(l, i, ink, accent, paper, ::t, Modifier.padding(horizontal = pad), data.currency) }
            DashedRule(ink, Modifier.padding(horizontal = pad))
            if (data.summary.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(horizontal = pad), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                data.summary.forEach { s ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(s.name, style = t(10.sp, alpha = 0.75f), modifier = Modifier.weight(1f))
                        Text(s.amount, style = t(10.sp, alpha = 0.75f))
                    }
                }
            }
            // Full-bleed total band.
            Row(Modifier.fillMaxWidth().background(accent).padding(horizontal = pad, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("الإجمالي", "Total"), style = t(12.sp, color = paper, weight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                Text(data.total, style = t(22.sp, color = paper, weight = FontWeight.Bold))
                Text(" " + data.currency, style = t(11.sp, color = paper, weight = FontWeight.SemiBold))
            }
            if (caption.isNotBlank()) Text("“$caption”", style = t(11.sp, alpha = 0.8f, italic = true), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = pad))
            if (style.signature.isNotEmpty) SignatureMark(style.signature, ink, Modifier.padding(horizontal = pad))
            if (style.instapayQr && style.instapayAddress.isNotBlank()) InstapayQr(style.instapayAddress, ink, paper, Modifier.padding(horizontal = pad))
            Barcode(ink, Modifier.padding(horizontal = pad))
            if (watermark) Text(APP_WATERMARK, style = t(9.sp, alpha = 0.45f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        if (style.stamp != ReceiptStamp.None) Stamp(style.stampText.ifBlank { theme.stampLabel }, style.stamp, accent, paper, t(17.sp, color = accent, weight = FontWeight.ExtraBold), stampScale.value)
        Stickers(style.stickers, playKey)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.paperTexture(p: ReceiptPaper, ink: Color) {
    when (p) {
        ReceiptPaper.Plain -> Unit
        ReceiptPaper.Vintage -> {
            drawRect(Color(0xFFB08850).copy(alpha = 0.22f))
            drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0xFF6B4A22).copy(alpha = 0.35f)), center = center, radius = size.maxDimension * 0.75f))
            var seed = 12345L
            fun next(): Float { seed = (seed * 1103515245L + 12345L) and 0x7fffffffL; return (seed % 10000L) / 10000f }
            repeat(90) { drawCircle(Color(0xFF5A3E1B).copy(alpha = 0.10f + next() * 0.18f), radius = 0.6f + next() * 2.2f, center = Offset(next() * size.width, next() * size.height)) }
        }
        ReceiptPaper.Lined -> { var y = 26.dp.toPx(); while (y < size.height) { drawLine(ink.copy(alpha = 0.07f), Offset(0f, y), Offset(size.width, y), 1f); y += 26.dp.toPx() } }
        ReceiptPaper.Grid -> {
            var y = 22.dp.toPx(); while (y < size.height) { drawLine(ink.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f); y += 22.dp.toPx() }
            var x = 22.dp.toPx(); while (x < size.width) { drawLine(ink.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f); x += 22.dp.toPx() }
        }
    }
}

/** Tiny torn-receipt mark: two offset halves (lime-ish accent + ink), like the app logo. */
@Composable
private fun SplitMark(accent: Color, ink: Color) {
    Canvas(Modifier.size(14.dp)) {
        drawRoundRect(accent, Offset(0f, size.height * 0.08f), Size(size.width * 0.46f, size.height * 0.84f), CornerRadius(2.dp.toPx()))
        drawRoundRect(ink, Offset(size.width * 0.54f, 0f), Size(size.width * 0.46f, size.height * 0.84f), CornerRadius(2.dp.toPx()))
    }
}

@Composable
private fun DashedRule(ink: Color, modifier: Modifier) {
    Box(modifier.fillMaxWidth().height(2.dp).drawBehind {
        drawLine(ink.copy(alpha = 0.25f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
    })
}

@Composable
private fun PersonRow(
    l: com.billsplitter.app.feature.receipt.domain.model.ReceiptLine, index: Int, ink: Color, accent: Color, paper: Color,
    t: (TextUnit, Color, FontWeight, Float, Boolean) -> TextStyle, modifier: Modifier, currency: String,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(if (index % 2 == 0) accent else ink.copy(alpha = 0.8f)), contentAlignment = Alignment.Center) {
            Text(l.name.trim().take(1), style = t(10.sp, paper, FontWeight.Bold, 1f, false))
        }
        // Name + items take the free space (ellipsized); the dotted leader fills under them; the amount never wraps.
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(l.name, style = t(12.sp, ink, FontWeight.SemiBold, 1f, false), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Box(Modifier.weight(1f).padding(horizontal = 4.dp).height(10.dp).drawBehind {
                    drawLine(ink.copy(alpha = 0.3f), Offset(0f, size.height * 0.8f), Offset(size.width, size.height * 0.8f), 1.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 6f)))
                })
            }
            if (l.detail.isNotBlank()) Text(l.detail, style = t(9.sp, ink, FontWeight.Normal, 0.6f, false), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(l.amount, style = t(12.sp, ink, FontWeight.Bold, 1f, false), maxLines = 1, softWrap = false)
    }
}

/** Decorative barcode (fixed pattern so every capture looks the same). */
@Composable
private fun Barcode(ink: Color, modifier: Modifier) {
    Canvas(modifier.fillMaxWidth().height(24.dp)) {
        val widths = intArrayOf(2, 1, 3, 1, 1, 2, 1, 3, 2, 1, 1, 2, 3, 1, 2, 1, 1, 3, 1, 2)
        val unit = 1.6.dp.toPx(); var x = size.width * 0.18f; var i = 0
        while (x < size.width * 0.82f) {
            val w = widths[i % widths.size] * unit
            if (i % 2 == 0) drawRect(ink.copy(alpha = 0.85f), Offset(x, 0f), Size(w, size.height))
            x += w + unit; i++
        }
    }
}

/** Floating tilted stamp over the people block (canvas: left side, top 150, −14°). */
@Composable
private fun BoxScope.Stamp(text: String, kind: ReceiptStamp, accent: Color, paper: Color, style: TextStyle, scale: Float) {
    val base = Modifier.align(Alignment.TopEnd).padding(top = 150.dp, end = 14.dp).scale(scale).rotate(-14f).graphicsLayer { alpha = 0.88f }
    val m = when (kind) {
        ReceiptStamp.Round -> base.size(92.dp).border(3.dp, accent, CircleShape).padding(4.dp).border(1.dp, accent, CircleShape).background(paper.copy(alpha = 0.6f), CircleShape)
        ReceiptStamp.Box -> base.border(3.dp, accent, RoundedCornerShape(2.dp)).background(paper.copy(alpha = 0.7f)).padding(horizontal = 10.dp, vertical = 4.dp)
        else -> base.border(3.dp, accent, RoundedCornerShape(10.dp)).padding(2.dp).border(1.dp, accent, RoundedCornerShape(8.dp)).background(paper.copy(alpha = 0.75f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 3.dp)
    }
    Box(m, contentAlignment = Alignment.Center) { Text(text, style = style, textAlign = TextAlign.Center, maxLines = 2) }
}

/** Stickers on the corners, slightly outside the paper, popping in on replay. */
@Composable
private fun BoxScope.Stickers(stickers: List<String>, playKey: Int) {
    if (stickers.isEmpty()) return
    val pop = remember { Animatable(1f) }
    LaunchedEffect(playKey, stickers.size) { pop.snapTo(0.4f); pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    val spots = listOf(
        Triple(Alignment.TopStart, Offset(-14f, -16f), -14f), Triple(Alignment.TopEnd, Offset(14f, 70f), 12f),
        Triple(Alignment.BottomStart, Offset(-12f, -90f), 10f), Triple(Alignment.BottomEnd, Offset(16f, -20f), -10f),
    )
    stickers.take(ReceiptStyle.MAX_STICKERS).forEachIndexed { i, e ->
        val (align, off, tilt) = spots[i]
        Text(e, fontSize = 38.sp, modifier = Modifier.align(align).offset(off.x.dp, off.y.dp).rotate(tilt).scale(pop.value))
    }
}

@Composable
private fun SignatureMark(sig: Signature, ink: Color, modifier: Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Canvas(Modifier.fillMaxWidth(0.62f).height(52.dp)) {
            sig.strokes.forEach { st ->
                val path = Path()
                st.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x * size.width, y * size.height) else path.lineTo(x * size.width, y * size.height) }
                drawPath(path, ink, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        Box(Modifier.fillMaxWidth(0.62f).height(1.dp).background(ink.copy(alpha = 0.3f)))
        Text(tr("توقيع", "Signature"), style = TextStyle(fontSize = 9.sp, color = ink.copy(alpha = 0.55f)))
    }
}

@Composable
private fun InstapayQr(address: String, ink: Color, paper: Color, modifier: Modifier) {
    val qr = io.github.alexzhirkevich.qrose.rememberQrCodePainter(
        data = address,
        colors = io.github.alexzhirkevich.qrose.options.QrColors(dark = io.github.alexzhirkevich.qrose.options.QrBrush.solid(ink)),
    )
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, ink.copy(alpha = 0.25f), RoundedCornerShape(12.dp)).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(qr, contentDescription = tr("كود إنستاباي", "InstaPay code"), modifier = Modifier.size(58.dp).background(paper))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tr("ادفع بإنستاباي", "Pay with InstaPay"), style = TextStyle(fontSize = 11.sp, color = ink, fontWeight = FontWeight.Bold))
            Text(address, style = TextStyle(fontSize = 10.sp, color = ink.copy(alpha = 0.75f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Ramadan lanterns hanging from the top edge, swinging gently. */
@Composable
private fun Lanterns(accent: Color) {
    val swing = rememberInfiniteTransition(label = "lanterns")
    val angle by swing.animateFloat(-7f, 7f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "swing")
    val gold = Color(0xFFF0C14B)
    Row(Modifier.fillMaxWidth().height(62.dp).offset(y = (-20).dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf(44.dp to 1f, 60.dp to -1f, 36.dp to 0.7f).forEachIndexed { i, (len, dir) ->
            Canvas(Modifier.width(30.dp).height(len + 6.dp).graphicsLayer { rotationZ = angle * dir; transformOrigin = TransformOrigin(0.5f, 0f) }) {
                val cx = size.width / 2; val body = 28.dp.toPx(); val top = size.height - body
                drawLine(accent.copy(alpha = 0.7f), Offset(cx, 0f), Offset(cx, top), 1.5.dp.toPx())
                drawRoundRect(gold, Offset(cx - 7.dp.toPx(), top), Size(14.dp.toPx(), 5.dp.toPx()), CornerRadius(2.dp.toPx()))
                val glass = Path().apply {
                    moveTo(cx - 6.dp.toPx(), top + 5.dp.toPx()); lineTo(cx + 6.dp.toPx(), top + 5.dp.toPx())
                    lineTo(cx + 10.dp.toPx(), top + 14.dp.toPx()); lineTo(cx + 6.dp.toPx(), top + 23.dp.toPx())
                    lineTo(cx - 6.dp.toPx(), top + 23.dp.toPx()); lineTo(cx - 10.dp.toPx(), top + 14.dp.toPx()); close()
                }
                drawPath(glass, Brush.radialGradient(listOf(Color(0xFFFFE9A8), if (i == 1) accent else gold), center = Offset(cx, top + 14.dp.toPx()), radius = 11.dp.toPx()))
                drawPath(glass, gold, style = Stroke(1.5.dp.toPx()))
                drawLine(gold, Offset(cx, top + 5.dp.toPx()), Offset(cx, top + 23.dp.toPx()), 1.dp.toPx())
                drawRoundRect(gold, Offset(cx - 4.dp.toPx(), top + 23.dp.toPx()), Size(8.dp.toPx(), 4.dp.toPx()), CornerRadius(2.dp.toPx()))
            }
        }
    }
}
