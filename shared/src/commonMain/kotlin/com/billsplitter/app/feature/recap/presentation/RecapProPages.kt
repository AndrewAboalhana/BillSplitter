/**
 * RecapProPages — the Pro year story (canvas WrapP1–WrapP6): foil, every day, private money, collectible card, table.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.RecapColors
import com.billsplitter.app.feature.profile.presentation.localDigits
import com.billsplitter.app.feature.recap.domain.model.Recap
import com.billsplitter.app.feature.recap.domain.model.RecapCalendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val FULL_TURN = 2 * PI.toFloat()

@Composable
internal fun BoxScope.ProIntroPage(r: Recap, foil: State<Float>, onIntent: (RecapIntent) -> Unit) {
    Torn(Modifier.padding(top = 80.dp).fillMaxWidth().height(570.dp), periodMs = 7000) {
        BigDigits(RecapCopy.yearRows(r.period.year), 288f, RecapColors.Paper, Modifier.fillMaxSize(), foil = foil, extrude = 16)
    }
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val hi = r.name.takeIf { it.isNotBlank() && it.length <= 12 }
        BoardText(
            if (hi != null) tr("$hi، دي سنتك.\nكل يوم فيها.", "$hi, this is your year.\nEvery day of it.") else tr("دي سنتك.\nكل يوم فيها.", "This is your year.\nEvery day of it."),
            30f, RecapColors.Paper,
        )
        BoardButton(tr("ابدأ", "Start"), RecapColors.Lime, RecapColors.Forest, foil = foil) { onIntent(RecapIntent.Next) }
    }
}

/** 12 columns × days: every lit dot is a day with bills, the ringed one is the busiest. */
@Composable
internal fun BoxScope.ProDaysPage(r: Recap) {
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 90.dp)) {
        BoardText(tr("${RecapCopy.ar(r.litDays, "ليلة", "ليلتين", "ليالي", "ليلة")} منوّرة", "${r.litDays} lit nights"), 40f, RecapColors.Paper, maxLines = 1)
        BoardText(tr("كل نقطة يوم. اللي منوّر، كنت قاعد فيه مع ناس.", "Every dot is a day. The lit ones, you were out with people."), 16f, RecapColors.NightText, Modifier.padding(top = 8.dp), weight = FontWeight.Normal, lineHeight = 1.6f)
    }
    val lit = remember(r) { r.days.associate { (it.month to it.day) to it.bills } }
    val best = r.bestDay?.takeIf { it.bills >= 2 }
    val t = rememberLoop(6000)
    val measurer = rememberTextMeasurer()
    val label = smallStyle(11f, RecapColors.NightText, FontWeight.Normal)
    val rtl = I18n.isRtl
    Canvas(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(0.dp, 194.dp).size(390.dp, 512.dp)) {
        val u = density
        for (m in 1..12) {
            val fromStart = 30f + (m - 1) * 30f
            val x = (if (rtl) 390f - fromStart else fromStart) * u
            for (d in 1..RecapCalendar.daysIn(r.period.year, m)) {
                val c = Offset(x, (16f + (d - 1) * 15.2f) * u)
                val n = lit[m to d]
                when {
                    n == null -> drawCircle(RecapColors.NightDot, 2f * u, c)
                    best != null && best.month == m && best.day == d -> {
                        drawCircle(RecapColors.Lime, 12f * u, c)
                        drawCircle(RecapColors.Lime, 17f * u, c, style = Stroke(2f * u))
                    }
                    else -> {
                        val twinkle = 0.78f + 0.22f * (0.5f + 0.5f * sin(FULL_TURN * (t.value * (1 + d % 2) + (m * 31 + d) * 0.13f)))
                        drawCircle(RecapColors.Glints[(m * 5 + d) % RecapColors.Glints.size], (when (n) { 1 -> 6f; 2 -> 7.5f; else -> 9f }) * u, c, alpha = twinkle)
                    }
                }
            }
            val l = measurer.measure(RecapCopy.monthShort(m), label)
            drawText(l, topLeft = Offset(x - l.size.width / 2, 490f * u))
        }
    }
    Row(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(34.dp)) { drawCircle(RecapColors.Lime, 12f * density); drawCircle(RecapColors.Lime, 16f * density, style = Stroke(2f * density)) }
        BoardText(RecapCopy.bestDayLine(r), 17f, RecapColors.Paper, Modifier.weight(1f), weight = FontWeight.SemiBold, lineHeight = 1.5f)
    }
}

/** My share per month as receipts hanging from a rail. Private: this page has no share button. */
@Composable
internal fun BoxScope.ProMoneyPage(r: Recap, foil: State<Float>) {
    val top = r.months.indices.maxByOrNull { r.months[it].cents } ?: 0
    val max = r.months.maxOf { it.cents }.coerceAtLeast(1)
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drop.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val t = rememberLoop(5000)
    val measurer = rememberTextMeasurer()
    val label = smallStyle(10.5f, RecapColors.Forest, FontWeight.Bold)
    val rtl = I18n.isRtl
    Canvas(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(0.dp, 92.dp).size(390.dp, 480.dp)) {
        val u = density; val bw = 26f * u
        for (m in 0 until 12) {
            val fromStart = 16f + m * 30.6f
            val x = if (rtl) (390f - fromStart) * u - bw else fromStart * u
            val h = (60f + r.months[m].cents.toFloat() / max * 390f * drop.value) * u
            rotate(1.1f * sin(FULL_TURN * (t.value + m * 0.17f)), pivot = Offset(x + bw / 2, 0f)) {
                val p = Path().apply {
                    moveTo(x, -10f * u); lineTo(x + bw, -10f * u); lineTo(x + bw, h)
                    for (k in 0 until 4) { lineTo(x + bw - bw / 4 * (k + 0.5f), h + 7f * u); lineTo(x + bw - bw / 4 * (k + 1), h) }
                    close()
                }
                if (m == top) drawPath(p, Brush.linearGradient(RecapColors.Foil, Offset(x, 0f), Offset(x + bw, h)))
                else drawPath(p, if (m % 2 == 0) RecapColors.ReceiptA else RecapColors.ReceiptB)
                var y = 22f
                while (y < h / u - 26f) {
                    val w = listOf(8f, 14f, 11f)[(m + (y / 15).toInt()) % 3]
                    drawLine(RecapColors.Forest, Offset(x + 6f * u, y * u), Offset(x + (6f + w) * u, y * u), 2.4f * u, StrokeCap.Butt, alpha = 0.45f)
                    y += 15f
                }
                val l = measurer.measure(RecapCopy.monthShort(m + 1), label)
                drawText(l, topLeft = Offset(x + (bw - l.size.width) / 2, h - l.size.height))
            }
        }
    }
    Box(Modifier.align(Alignment.TopCenter).padding(top = 90.dp).requiredWidth(2000.dp).height(8.dp).background(RecapColors.NightLine))
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 36.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            LockGlyph(RecapColors.NightText)
            BoardText(tr("ليك إنت بس، ومش بتتشارك", "Only you see this. It is never shared"), 13f, RecapColors.NightText, weight = FontWeight.Normal)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val v = RecapCopy.amount(r.mineCents / 100)
            BoardText(v, fitSize(v, 58f, 7, 40f), RecapColors.Paper, Modifier.foilMask(foil), maxLines = 1)
            BoardText(tr("ج.م نصيبك", "EGP, your share"), 20f, RecapColors.Paper, maxLines = 1)
        }
        BoardText(RecapCopy.topMonthLine(r), 18f, RecapColors.Paper, weight = FontWeight.SemiBold, lineHeight = 1.5f)
    }
}

@Composable
internal fun BoxScope.ProCardPage(r: Recap, foil: State<Float>) {
    BoardText(tr("كارتك نزل", "Your card dropped"), 40f, RecapColors.Paper, Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 92.dp), maxLines = 1)
    val sway = rememberSway(7000)
    var drag by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.align(Alignment.TopCenter).padding(top = 172.dp)
            .pointerInput(Unit) {
                detectDragGestures(onDragEnd = { drag = Offset.Zero }, onDragCancel = { drag = Offset.Zero }) { change, d -> change.consume(); drag += d }
            }
            .graphicsLayer {
                cameraDistance = 16f
                val held = drag != Offset.Zero
                rotationY = if (held) (drag.x / density / 6f).coerceIn(-28f, 28f) else -11f + 22f * sway.value
                rotationX = if (held) (-drag.y / density / 8f).coerceIn(-18f, 18f) else 4f - 8f * sway.value
            },
    ) { PersonaCard(r, foil) }
    BoardText(
        tr("لفّ الكارت بصباعك والـ foil يلمع. ", "Turn it with your finger and watch the foil. ") + RecapCopy.personaLine(r), 18f, RecapColors.Paper,
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp), weight = FontWeight.SemiBold, lineHeight = 1.5f,
    )
}

/** The six people I split with most, around one table; more bills = a bigger seat. */
@Composable
internal fun BoxScope.ProTablePage(r: Recap) {
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 92.dp)) {
        BoardText(tr("ترابيزة ${localDigits(r.period.year)}", "The ${r.period.year} table"), 40f, RecapColors.Paper, maxLines = 1)
        BoardText(tr("كل ما قعدتوا أكتر، الكرسي كبر.", "The more you sat together, the bigger the seat."), 16f, RecapColors.NightText, Modifier.padding(top = 8.dp), weight = FontWeight.Normal)
    }
    Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(0.dp, 190.dp).size(390.dp, 480.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(195f * density, 235f * density)
            drawCircle(RecapColors.NightTable, 112f * density, c)
            drawCircle(RecapColors.NightLine, 112f * density, c, style = Stroke(2f * density))
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top = 186.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BoardText(localDigits(r.people + 1), 46f, RecapColors.Paper, lineHeight = 1.2f)
            BoardText(tr("على ترابيزتك", "at your table"), 14f, RecapColors.NightText, weight = FontWeight.Normal)
        }
        val people = r.topPeople.take(6)
        val max = people.maxOf { it.count }.coerceAtLeast(1)
        people.forEachIndexed { k, p ->
            val weight = 23f * p.count / max
            val rad = 26f + weight * 1.4f
            val a = -PI.toFloat() / 2 + k * FULL_TURN / people.size
            val reach = 112f + rad * 0.42f
            val x = 195f + reach * cos(a); val y = 235f + reach * 1.06f * sin(a)
            val bob = rememberSway(3000 + k * 350)
            Column(
                Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset((x - rad).dp, (y - rad).dp)
                    .graphicsLayer { translationY = -10f * density * bob.value }
                    .size((rad * 2).dp).clip(CircleShape).background(RecapColors.Seats[k % RecapColors.Seats.size]).padding(horizontal = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                BoardText(p.name, fitSize(p.name, 13f + weight * 0.25f, 7, 10f), RecapColors.Ink, align = TextAlign.Center, maxLines = 1)
                BoardText(localDigits(p.count), 13f + weight * 0.2f, RecapColors.Ink, weight = FontWeight.SemiBold, lineHeight = 1.1f)
            }
        }
    }
    BoardText(
        RecapCopy.tableLine(r), 19f, RecapColors.Paper, Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 36.dp),
        weight = FontWeight.SemiBold, lineHeight = 1.55f,
    )
}

@Composable
internal fun BoxScope.ProSharePage(r: Recap, finish: RecapFinish, foil: State<Float>, layer: GraphicsLayer, onIntent: (RecapIntent) -> Unit) {
    val sway = rememberSway(8000)
    Box(
        Modifier.align(Alignment.TopCenter).padding(top = 88.dp)
            .graphicsLayer { cameraDistance = 16f; rotationY = -11f + 22f * sway.value; rotationX = 4f - 8f * sway.value },
    ) { YearCard(r, finish, foil, Modifier.recordStory(layer, finish.story)) }
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FinishRow(finish, foil) { onIntent(RecapIntent.FinishPicked(it)) }
        BoardButton(tr("شاركها ستوري", "Share as a story"), RecapColors.Lime, RecapColors.Forest, foil = foil) { onIntent(RecapIntent.ShareClicked) }
        BoardText(tr("مفيش مبالغ في الكارت", "No amounts on the card"), 13f, RecapColors.NightText, weight = FontWeight.Normal)
    }
}

/** Style for text measured straight onto a canvas. */
@Composable
internal fun smallStyle(size: Float, color: androidx.compose.ui.graphics.Color, weight: FontWeight) =
    androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(
        color = color, fontWeight = weight, fontSize = with(LocalDensity.current) { size.dp.toSp() }, lineHeight = with(LocalDensity.current) { (size * 1.4f).dp.toSp() },
    )
