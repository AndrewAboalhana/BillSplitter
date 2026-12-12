/**
 * ReceiptCard
 *
 * The themed receipt itself (paper, zigzag edges, people/lines, totals band, stamp, caption, watermark, motion). Shared by Studio, Memories and the PNG share.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.presentation

import io.github.alexzhirkevich.qrose.options.solid
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.billsplitter.app.feature.receipt.domain.model.Signature
import com.billsplitter.app.core.i18n.tr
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
import com.billsplitter.app.feature.receipt.domain.model.APP_WATERMARK
import com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground
import com.billsplitter.app.generated.resources.Res
import com.billsplitter.app.generated.resources.amiri_bold
import com.billsplitter.app.generated.resources.amiri_regular
import com.billsplitter.app.generated.resources.arefruqaa_bold
import com.billsplitter.app.generated.resources.arefruqaa_regular
import com.billsplitter.app.generated.resources.lalezar_regular
import org.jetbrains.compose.resources.Font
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
    /** The user's own background photo (device only). Null with [ReceiptBackground.Photo] → calm gradient. */
    photo: ImageBitmap? = null,
) {
    val paper = Color(theme.paper)
    val ink = Color(theme.ink)
    val accent = Color(theme.accent)
    // Real Arabic fonts (bundled): the system Serif/Monospace families have no Arabic glyphs, so they changed nothing.
    val amiri = FontFamily(Font(Res.font.amiri_regular, FontWeight.Normal), Font(Res.font.amiri_bold, FontWeight.Bold))
    val ruqaa = FontFamily(Font(Res.font.arefruqaa_regular, FontWeight.Normal), Font(Res.font.arefruqaa_bold, FontWeight.Bold))
    val display = FontFamily(Font(Res.font.lalezar_regular, FontWeight.Normal))
    val family = when (style.font) {
        ReceiptFont.Default -> null
        ReceiptFont.Classic -> amiri
        ReceiptFont.Ruqaa -> ruqaa
        ReceiptFont.Display -> display
    }
    fun TextStyle.f() = if (family == null) this else copy(fontFamily = family)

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
        // Photo: the image is drawn below; the gradient is a soft scrim so the paper keeps its edge (or the fallback when no photo).
        ReceiptBackground.Photo -> if (photo != null) Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.35f)))
            else Brush.verticalGradient(listOf(accent.copy(alpha = 0.18f), accent.copy(alpha = 0.04f)))
    }
    val outerPad = if (bg != null) 20.dp else 0.dp

    Box(
        modifier.fillMaxWidth().let { if (bg != null) it.clip(RoundedCornerShape(28.dp)) else it }
            .drawBehind {
                if (style.background == ReceiptBackground.Photo && photo != null) drawCoverImage(photo)
                if (bg != null) drawRect(bg)
            }
            .padding(outerPad),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.fillMaxWidth()
                .graphicsLayer { translationY = -(1f - drop.value) * 120f; alpha = 0.2f + 0.8f * drop.value }
                .clip(RoundedCornerShape(20.dp)).background(paper)
                .drawBehind {
                    when (style.paper) {
                        ReceiptPaper.Plain -> Unit
                        ReceiptPaper.Vintage -> {
                            // Old paper: sepia wash, darker edges, scattered specks (seeded so the look is stable).
                            drawRect(Color(0xFFB08850).copy(alpha = 0.22f))
                            drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0xFF6B4A22).copy(alpha = 0.35f)), center = center, radius = size.maxDimension * 0.75f))
                            var seed = 12345L
                            fun next(): Float { seed = (seed * 1103515245L + 12345L) and 0x7fffffffL; return (seed % 10000L) / 10000f }
                            repeat(70) {
                                drawCircle(Color(0xFF5A3E1B).copy(alpha = 0.10f + next() * 0.18f), radius = 0.6f + next() * 2.2f, center = Offset(next() * size.width, next() * size.height))
                            }
                        }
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
            if (style.motion == ReceiptMotion.Lanterns) Lanterns(accent, playKey)
            if (theme.emojis.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    theme.emojis.forEachIndexed { i, e ->
                        // Confetti: each emoji drifts up into place at a slightly different pace.
                        val t = if (style.motion == ReceiptMotion.Confetti) (confetti.value * (1f + i * 0.15f)).coerceAtMost(1f) else 1f
                        Text(e, fontSize = 26.sp, modifier = Modifier.graphicsLayer { translationY = (1f - t) * 60f; alpha = t })
                    }
                }
            }
            Text("🧾 Split", style = MaterialTheme.typography.titleMedium.copy(color = ink, fontWeight = FontWeight.Bold).f())
            Dash(ink)
            data.lines.forEach { l ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(l.name, style = MaterialTheme.typography.bodyMedium.copy(color = ink).f())
                    Text("${l.amount} ${data.currency}", style = MaterialTheme.typography.bodyMedium.copy(color = ink).f())
                }
            }
            Dash(ink)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tr("الإجمالي", "Total"), style = MaterialTheme.typography.titleMedium.copy(color = ink, fontWeight = FontWeight.Bold).f())
                Text("${data.total} ${data.currency}", style = MaterialTheme.typography.titleMedium.copy(color = accent, fontWeight = FontWeight.Bold).f())
            }
            if (caption.isNotBlank()) Text(caption, style = MaterialTheme.typography.bodyMedium.copy(color = ink, textAlign = TextAlign.Center).f())
            if (style.signature.isNotEmpty) SignatureMark(style.signature, ink)
            if (style.instapayQr && style.instapayAddress.isNotBlank()) InstapayQr(style.instapayAddress, ink, paper)
            if (style.stamp != ReceiptStamp.None) {
                val stampMod = Modifier.padding(top = 4.dp).scale(stampScale.value).rotate(-8f).let {
                    when (style.stamp) {
                        ReceiptStamp.Round -> it.border(2.dp, accent, CircleShape).padding(horizontal = 18.dp, vertical = 14.dp)
                        ReceiptStamp.Box -> it.border(2.dp, accent, RoundedCornerShape(6.dp)).padding(horizontal = 12.dp, vertical = 6.dp)
                        else -> it
                    }
                }
                Text(style.stampText.ifBlank { theme.stampLabel }, modifier = stampMod, style = MaterialTheme.typography.titleMedium.copy(color = accent, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center).f())
            }
            if (watermark) Text(APP_WATERMARK, style = MaterialTheme.typography.labelSmall.copy(color = ink.copy(alpha = 0.5f)).f())
        }
        Stickers(style.stickers, playKey)
    }
}

/** Centre-crop [img] to fill the whole draw area. */
private fun DrawScope.drawCoverImage(img: ImageBitmap) {
    val scale = maxOf(size.width / img.width, size.height / img.height)
    val w = (size.width / scale).toInt().coerceAtMost(img.width); val h = (size.height / scale).toInt().coerceAtMost(img.height)
    drawImage(
        img, srcOffset = IntOffset((img.width - w) / 2, (img.height - h) / 2), srcSize = IntSize(w, h),
        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
    )
}

/** Stickers sit on the paper's corners / edges, slightly tilted, and pop in on replay. */
@Composable
private fun BoxScope.Stickers(stickers: List<String>, playKey: Int) {
    if (stickers.isEmpty()) return
    val pop = remember { Animatable(1f) }
    LaunchedEffect(playKey, stickers.size) { pop.snapTo(0.4f); pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    val spots = listOf(
        Triple(Alignment.TopStart, Offset(-10f, -14f), -14f), Triple(Alignment.TopEnd, Offset(10f, 40f), 12f),
        Triple(Alignment.BottomStart, Offset(-8f, -70f), 10f), Triple(Alignment.BottomEnd, Offset(12f, -24f), -10f),
    )
    stickers.take(ReceiptStyle.MAX_STICKERS).forEachIndexed { i, e ->
        val (align, off, tilt) = spots[i]
        Text(
            e, fontSize = 36.sp,
            modifier = Modifier.align(align).offset(off.x.dp, off.y.dp).rotate(tilt).scale(pop.value),
        )
    }
}

/** The hand-drawn signature, drawn in ink above a thin line with the "توقيع" label. */
@Composable
private fun SignatureMark(sig: Signature, ink: Color) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Canvas(Modifier.fillMaxWidth(0.7f).height(56.dp)) {
            sig.strokes.forEach { st ->
                val path = Path()
                st.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x * size.width, y * size.height) else path.lineTo(x * size.width, y * size.height) }
                drawPath(path, ink, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        Box(Modifier.fillMaxWidth(0.7f).height(1.dp).background(ink.copy(alpha = 0.35f)))
        Text(tr("توقيع", "Signature"), style = MaterialTheme.typography.labelSmall.copy(color = ink.copy(alpha = 0.6f)))
    }
}

/** InstaPay block: QR of the address (scan → copy / open InstaPay) + the address in text. */
@Composable
private fun InstapayQr(address: String, ink: Color, paper: Color) {
    val qr = io.github.alexzhirkevich.qrose.rememberQrCodePainter(
        data = address,
        colors = io.github.alexzhirkevich.qrose.options.QrColors(dark = io.github.alexzhirkevich.qrose.options.QrBrush.solid(ink)),
    )
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.5.dp, ink.copy(alpha = 0.25f), RoundedCornerShape(14.dp)).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(qr, contentDescription = tr("كود إنستاباي", "InstaPay code"), modifier = Modifier.size(72.dp).background(paper))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tr("ادفع بإنستاباي", "Pay with InstaPay"), style = MaterialTheme.typography.labelLarge.copy(color = ink, fontWeight = FontWeight.Bold))
            Text(address, style = MaterialTheme.typography.bodySmall.copy(color = ink.copy(alpha = 0.8f)))
        }
    }
}

/** Ramadan lanterns hanging from the top edge, swinging gently (resting pose when captured mid-swing is still complete). */
@Composable
private fun Lanterns(accent: Color, playKey: Int) {
    val swing = rememberInfiniteTransition(label = "lanterns")
    val angle by swing.animateFloat(-7f, 7f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "swing")
    val gold = Color(0xFFF0C14B)
    Row(Modifier.fillMaxWidth().height(70.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf(48.dp to 1f, 64.dp to -1f, 40.dp to 0.7f).forEachIndexed { i, (len, dir) ->
            Canvas(Modifier.size(34.dp, len + 6.dp).graphicsLayer { rotationZ = angle * dir; transformOrigin = TransformOrigin(0.5f, 0f) }) {
                val cx = size.width / 2; val body = 30.dp.toPx(); val top = size.height - body
                drawLine(accent.copy(alpha = 0.7f), Offset(cx, 0f), Offset(cx, top), 1.5.dp.toPx())
                // cap, glass body with a warm glow, ribs, bottom finial
                drawRoundRect(gold, Offset(cx - 7.dp.toPx(), top), Size(14.dp.toPx(), 5.dp.toPx()), CornerRadius(2.dp.toPx()))
                val glass = Path().apply {
                    moveTo(cx - 6.dp.toPx(), top + 5.dp.toPx()); lineTo(cx + 6.dp.toPx(), top + 5.dp.toPx())
                    lineTo(cx + 11.dp.toPx(), top + 15.dp.toPx()); lineTo(cx + 6.dp.toPx(), top + 25.dp.toPx())
                    lineTo(cx - 6.dp.toPx(), top + 25.dp.toPx()); lineTo(cx - 11.dp.toPx(), top + 15.dp.toPx()); close()
                }
                drawPath(glass, Brush.radialGradient(listOf(Color(0xFFFFE9A8), if (i == 1) accent else gold), center = Offset(cx, top + 15.dp.toPx()), radius = 12.dp.toPx()))
                drawPath(glass, gold, style = Stroke(1.5.dp.toPx()))
                drawLine(gold, Offset(cx, top + 5.dp.toPx()), Offset(cx, top + 25.dp.toPx()), 1.dp.toPx())
                drawRoundRect(gold, Offset(cx - 4.dp.toPx(), top + 25.dp.toPx()), Size(8.dp.toPx(), 4.dp.toPx()), CornerRadius(2.dp.toPx()))
            }
        }
    }
}

@Composable
private fun Dash(ink: Color) {
    Box(Modifier.fillMaxWidth().height(1.dp).drawBehind {
        drawLine(ink.copy(alpha = 0.4f), Offset(0f, 0f), Offset(size.width, 0f), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
    })
}
