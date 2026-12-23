/**
 * RecapYearPages — the free year story, six posters (canvas WrapY1–WrapY6).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.RecapColors
import com.billsplitter.app.feature.profile.presentation.localDigits
import com.billsplitter.app.feature.recap.domain.model.Recap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun BoxScope.YearIntroPage(r: Recap, onIntent: (RecapIntent) -> Unit) {
    Torn(Modifier.padding(top = 74.dp).fillMaxWidth().height(520.dp)) {
        BigDigits(RecapCopy.yearRows(r.period.year), 264f, RecapColors.Forest, Modifier.fillMaxSize())
    }
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BoardText(tr("سنة كاملة من\n«أنا عليّا كام؟»", "A whole year of\n“how much do I owe?”"), 30f, RecapColors.Forest)
        BoardButton(tr("يلا نشوف", "Let's see"), RecapColors.Forest, RecapColors.Lime) { onIntent(RecapIntent.Next) }
    }
}

@Composable
internal fun BoxScope.YearPiePage(r: Recap) {
    val all = r.people + 1
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 72.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            BoardText(localDigits(r.bills), if (r.bills > 99) 120f else 150f, RecapColors.Ink, lineHeight = 0.95f)
            BoardText(RecapCopy.billsNoun(r.bills), 34f, RecapColors.Ink, Modifier.padding(bottom = 14.dp))
        }
        BoardText(tr("اتقسموا على ${RecapCopy.persons(all)}.", "Split between $all people."), 24f, RecapColors.Ink, Modifier.padding(top = 10.dp), weight = FontWeight.SemiBold)
    }
    val pop = rememberSway(3600)
    val slices = all.coerceIn(2, 36)
    Canvas(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(0.dp, 284.dp).size(390.dp, 512.dp)) {
        val u = density; val c = Offset(195f * u, 300f * u); val rad = 212f * u
        val step = 2 * PI.toFloat() / slices
        val gap = (if (slices > 20) 3f else 5f) * u
        // My slice always points up and to the right, where its label is.
        val mine = -PI.toFloat() / 3
        for (k in 0 until slices) {
            val mid = mine + k * step
            val out = gap + if (k == 0) 46f * u * pop.value else 0f
            val o = Offset(c.x + out * cos(mid), c.y + out * sin(mid))
            drawArc(
                if (k == 0) RecapColors.Lime else RecapColors.Forest, (mid - step / 2) * 180f / PI.toFloat(), step * 180f / PI.toFloat(), true,
                Offset(o.x - rad, o.y - rad), Size(rad * 2, rad * 2),
            )
        }
    }
    val inside = slices < 9
    BoardText(
        tr("دي حتتك", "This one's yours"), if (inside) 22f else 19f, if (inside) RecapColors.Forest else RecapColors.Ink,
        Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(if (inside) 176.dp else 76.dp, if (inside) 450.dp else 322.dp).width(200.dp),
        align = if (inside) TextAlign.Center else TextAlign.Right, lineHeight = 1.3f,
    )
}

@Composable
internal fun BoxScope.YearPartnerPage(r: Recap) {
    val p = r.partner ?: return
    val title = tr("${p.name}. تاني؟", "${p.name}. Again?")
    BoardText(title, fitSize(title, 52f, 13, 30f), RecapColors.Ink, Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 96.dp), maxLines = 2)
    val t = rememberSway(4000)
    Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(0.dp, 190.dp).size(390.dp, 430.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val u = density; val rad = 172f * u; val y = 215f * u; val d = 9f * u * t.value
            val a = Offset(112f * u + d, y); val b = Offset(278f * u - d, y)
            fun circle(c: Offset) = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, rad)) }
            drawCircle(RecapColors.Forest, rad, a)
            drawCircle(RecapColors.Orange, rad, b)
            drawPath(Path().apply { op(circle(a), circle(b), PathOperation.Intersect) }, RecapColors.Lime)
        }
        BoardText(tr("إنت", "You"), 24f, RecapColors.Ink, Modifier.align(AbsoluteAlignment.TopRight).absoluteOffset((-22).dp, 192.dp).width(80.dp), align = TextAlign.Right)
        BoardText(p.name, fitSize(p.name, 24f, 6, 14f), RecapColors.Paper, Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(20.dp, 192.dp).width(84.dp), align = TextAlign.Left, maxLines = 1)
        Column(Modifier.align(Alignment.TopCenter).padding(top = 138.dp).width(200.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BoardText(localDigits(p.count), if (p.count > 99) 66f else 92f, RecapColors.Forest, lineHeight = 1f)
            BoardText(RecapCopy.timesNoun(p.count), 17f, RecapColors.Forest)
        }
    }
    BoardText(
        RecapCopy.partnerLine(r), 24f, RecapColors.Ink, Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 48.dp),
        weight = FontWeight.SemiBold, lineHeight = 1.45f,
    )
}

/** One cup ring per visit (up to 14), each with its own gap and weight. */
private val ringSpots = listOf(
    92 to 96, 214 to 70, 318 to 128, 60 to 214, 170 to 190, 286 to 238, 118 to 316, 228 to 330, 338 to 342, 48 to 404, 170 to 440, 292 to 452, 98 to 520, 232 to 556,
)

@Composable
internal fun BoxScope.YearPlacePage(r: Recap) {
    val p = r.place ?: return
    Canvas(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(0.dp, 78.dp).size(390.dp, 640.dp)) {
        val u = density
        val inks = listOf(RecapColors.Forest, RecapColors.Orange, RecapColors.Green, RecapColors.Forest)
        ringSpots.take(p.count.coerceIn(2, ringSpots.size)).forEachIndexed { k, (x, y) ->
            val rad = listOf(56f, 50f, 62f, 53f, 59f)[k % 5]; val c = Offset(x * u, y * u); val gap = 18f + (k * 7 % 5) * 7f
            val start = (k * 97 % 360).toFloat()
            drawArc(inks[k % 4], start, 360f - gap, false, Offset(c.x - rad * u, c.y - rad * u), Size(rad * 2 * u, rad * 2 * u), alpha = 0.92f, style = Stroke(listOf(11f, 9f, 13f)[k % 3] * u, cap = StrokeCap.Round))
            drawCircle(inks[k % 4], (rad - 11f) * u, Offset(c.x + 3 * u, c.y + 2 * u), alpha = 0.5f, style = Stroke(1.6f * u))
        }
    }
    Box(Modifier.align(Alignment.BottomCenter)) {
        Box(Modifier.matchParentSize().requiredWidth(2000.dp).background(RecapColors.Forest))
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 44.dp)) {
            BoardText(p.name, fitSize(p.name, 88f, 6, 34f), RecapColors.Lime, lineHeight = 1.1f, maxLines = 2)
            BoardText(tr("${RecapCopy.ar(p.count, "زيارة", "زيارتين", "زيارات", "زيارة")}. أكيد حفظوا طلبك.", "${p.count} visits. They know your order by now."), 22f, RecapColors.Paper, Modifier.padding(top = 4.dp), weight = FontWeight.SemiBold, lineHeight = 1.45f)
        }
    }
}

@Composable
internal fun BoxScope.YearPersonaPage(r: Recap) {
    Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(0.dp, 196.dp).requiredSize(520.dp).clip(CircleShape).background(RecapColors.Green))
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 94.dp)) {
        BoardText(tr("إنت السنة دي", "This year you were"), 22f, RecapColors.Paper, weight = FontWeight.SemiBold)
        BoardText(RecapCopy.personaTitle(r.persona), fitSize(RecapCopy.personaTitle(r.persona), 50f, 14), RecapColors.Lime, Modifier.padding(top = 2.dp), maxLines = 1)
    }
    val bob = rememberSway(3400)
    Canvas(
        Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(28.dp, 256.dp).size(340.dp, 370.dp)
            .graphicsLayer { translationY = -10f * density * bob.value; rotationZ = -2f + 4f * bob.value },
    ) { drawReceiptGuy(RecapColors.Lime, RecapColors.Forest, RecapColors.Paper, RecapColors.Orange) }
    BoardText(
        RecapCopy.personaLine(r), 22f, RecapColors.Paper, Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 44.dp),
        weight = FontWeight.SemiBold, lineHeight = 1.5f,
    )
}

@Composable
internal fun BoxScope.YearSharePage(r: Recap, foil: State<Float>, layer: GraphicsLayer, onIntent: (RecapIntent) -> Unit) {
    Box(Modifier.align(Alignment.TopCenter).padding(top = 90.dp).graphicsLayer { rotationZ = -2f }) {
        YearCard(r, RecapFinish.Lime, foil, Modifier.recordStory(layer, RecapFinish.Lime.story))
    }
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BoardText(tr("مفيش مبالغ في الكارت. دي بينا وبينك.", "No amounts on the card. That stays between us."), 13f, RecapColors.Paper.copy(alpha = 0.8f), weight = FontWeight.Normal, align = TextAlign.Center)
        BoardButton(tr("شاركها ستوري", "Share as a story"), RecapColors.Lime, RecapColors.Forest) { onIntent(RecapIntent.ShareClicked) }
        ProTeaser(foil) { onIntent(RecapIntent.ProClicked) }
    }
}
