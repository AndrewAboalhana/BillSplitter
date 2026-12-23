/**
 * RecapCards — the shareable year card, the collectible persona card, and shared board pieces (button, calendar, fact rows).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.RecapColors
import com.billsplitter.app.feature.profile.presentation.localDigits
import com.billsplitter.app.feature.recap.domain.model.Recap
import com.billsplitter.app.feature.recap.domain.model.RecapCalendar

internal fun handleOf(r: Recap): String = r.username?.let { "@$it" } ?: r.name

/** 56dp pill. [foil] replaces [ground]. */
@Composable
internal fun BoardButton(text: String, ground: Color, ink: Color, modifier: Modifier = Modifier, foil: State<Float>? = null, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(56.dp).clip(CircleShape).then(if (foil != null) Modifier.foil(foil) else Modifier.background(ground))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BoardText(text, 17f, ink) }
}

/** "label ········ value" with a rule on top. */
@Composable
internal fun FactRow(label: String, value: String, ink: Color, line: Color, labelSize: Float = 15f, valueSize: Float = 21f, pad: Float = 7f, lock: Boolean = false) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(line))
        Row(Modifier.fillMaxWidth().padding(vertical = pad.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (lock) LockGlyph(ink)
            BoardText(label, labelSize, ink, weight = FontWeight.Normal, maxLines = 1)
            BoardText(value, valueSize, ink, Modifier.weight(1f), align = TextAlign.End, maxLines = 1)
        }
    }
}

@Composable
internal fun LockGlyph(ink: Color) {
    Canvas(Modifier.size(15.dp)) {
        val u = size.width / 24f
        val s = androidx.compose.ui.graphics.drawscope.Stroke(1.9f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawRoundRect(ink, androidx.compose.ui.geometry.Offset(4 * u, 11 * u), androidx.compose.ui.geometry.Size(16 * u, 10 * u), androidx.compose.ui.geometry.CornerRadius(3 * u), style = s)
        drawArc(ink, 180f, 180f, false, androidx.compose.ui.geometry.Offset(8 * u, 3 * u), androidx.compose.ui.geometry.Size(8 * u, 8 * u), style = s)
        drawLine(ink, androidx.compose.ui.geometry.Offset(8 * u, 7 * u), androidx.compose.ui.geometry.Offset(8 * u, 11 * u), 1.9f * u)
        drawLine(ink, androidx.compose.ui.geometry.Offset(16 * u, 7 * u), androidx.compose.ui.geometry.Offset(16 * u, 11 * u), 1.9f * u)
    }
}

/** Month grid, week starting Saturday; lit days are filled. */
@Composable
internal fun MonthGrid(r: Recap, ring: Color, ink: Color, fill: Color, foil: State<Float>? = null) {
    val month = r.period.month ?: return
    val lit = r.days.map { it.day }.toSet()
    val offset = RecapCalendar.weekdayFromSaturday(r.period.year, month, 1)
    val total = RecapCalendar.daysIn(r.period.year, month)
    val rows = (offset + total + 6) / 7
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (rows > 5) 9.dp else 19.dp)) {
        for (row in 0 until rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (col in 0 until 7) {
                    val d = row * 7 + col - offset + 1
                    if (d !in 1..total) { Box(Modifier.size(43.dp)); continue }
                    val on = d in lit
                    Box(
                        Modifier.size(43.dp).clip(CircleShape).then(
                            when { on && foil != null -> Modifier.foil(foil); on -> Modifier.background(fill); else -> Modifier.border(2.dp, ring, CircleShape) },
                        ),
                        contentAlignment = Alignment.Center,
                    ) { BoardText(localDigits(d), 15f, if (on) ink else ring, weight = if (on) FontWeight.Bold else FontWeight.Normal) }
                }
            }
        }
    }
}

private fun wordmark(dot: Color): AnnotatedString = buildAnnotatedString { append("split"); withStyle(SpanStyle(color = dot)) { append(".") } }

/** The year card people post: persona, partner, place, counts. Never any amounts. */
@Composable
internal fun YearCard(r: Recap, finish: RecapFinish, foil: State<Float>, modifier: Modifier = Modifier) {
    val ink = finish.ink
    Box(
        modifier.size(266.dp, 474.dp).clip(RoundedCornerShape(26.dp)).then(finish.ground?.let { Modifier.background(it) } ?: Modifier.foil(foil)).padding(18.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Text(
                wordmark(finish.dot),
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(
                    color = ink, textDirection = androidx.compose.ui.text.style.TextDirection.Ltr, fontWeight = FontWeight.Bold, fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.toSp() },
                ),
            )
            BoardText(handleOf(r), 12f, ink, Modifier.weight(1f), weight = FontWeight.SemiBold, align = TextAlign.End, maxLines = 1)
        }
        Torn(Modifier.padding(top = 26.dp).fillMaxWidth().height(232.dp), amp = 5.dp, step = 20.dp, drift = 0.6f) {
            BigDigits(RecapCopy.yearRows(r.period.year), 118f, ink, Modifier.fillMaxSize())
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            @Composable fun row(a: String, b: String) = FactRow(a, b, ink, ink, 12f, 16f, 6f)
            row(tr("شخصيتي", "I am"), RecapCopy.personaTitle(r.persona))
            r.partner?.let { row(tr("شريكي", "My partner"), it.name) }
            r.place?.let { row(tr("مكاني", "My place"), it.name) }
            row(tr("قسمت", "I split"), tr("${RecapCopy.bills(r.bills)} مع ${RecapCopy.persons(r.people)}", "${RecapCopy.bills(r.bills)} with ${r.people}"))
        }
    }
}

/** Foil-framed collectible (canvas WrapP4). */
@Composable
internal fun PersonaCard(r: Recap, foil: State<Float>, modifier: Modifier = Modifier) {
    val bob = rememberSway(3400)
    Box(modifier.size(300.dp, 452.dp).clip(RoundedCornerShape(30.dp)).foil(foil).padding(9.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(RecapColors.Forest)) {
            Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(0.dp, 34.dp).requiredSize(330.dp).clip(CircleShape).foil(foil))
            Canvas(
                Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(22.dp, 66.dp).size(236.dp, 257.dp)
                    .graphicsLayer { translationY = -10f * bob.value * density; rotationZ = -2f + 4f * bob.value },
            ) { drawReceiptGuy(RecapColors.Forest, RecapColors.Lime, RecapColors.Forest, Color.White) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                BoardText(handleOf(r), 12f, RecapColors.Paper, Modifier.weight(1f), weight = FontWeight.SemiBold, maxLines = 1)
                BoardText(localDigits(r.period.year), 12f, RecapColors.Paper, weight = FontWeight.SemiBold)
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(RecapColors.Forest).padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)) {
                BoardText(RecapCopy.personaTitle(r.persona), fitSize(RecapCopy.personaTitle(r.persona), 28f, 16, 20f), RecapColors.Lime, Modifier.fillMaxWidth(), lineHeight = 1.3f, align = TextAlign.Center, maxLines = 1)
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    @Composable fun stat(n: Int, label: String) = Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        BoardText(localDigits(n), 21f, RecapColors.Paper, lineHeight = 1.2f)
                        BoardText(label, 11.5f, RecapColors.Paper, weight = FontWeight.Medium, maxLines = 1)
                    }
                    if (r.firstPayer > 0) stat(r.firstPayer, tr("دفعت الأول", "paid first")) else stat(r.bills, RecapCopy.billsNoun(r.bills))
                    r.partner?.let { stat(it.count, tr("${RecapCopy.timesNoun(it.count)} مع ${it.name}", "with ${it.name}")) }
                    stat(r.streakWeeks, tr("أسابيع سلسلة", "week streak"))
                }
            }
        }
    }
}

/** Finish picker under the Pro card. */
@Composable
internal fun FinishRow(selected: RecapFinish, foil: State<Float>, onPick: (RecapFinish) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        RecapFinish.entries.forEach { f ->
            val on = f == selected
            val name = when (f) {
                RecapFinish.Foil -> "Foil"; RecapFinish.Lime -> tr("لايم", "Lime"); RecapFinish.Fire -> tr("نار", "Fire")
                RecapFinish.Lavender -> tr("لافندر", "Lavender"); RecapFinish.Woods -> tr("غابة", "Forest")
            }
            Column(
                Modifier.width(62.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.RadioButton) { onPick(f) }.padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(Modifier.size(56.dp).then(if (on) Modifier.border(2.dp, RecapColors.Lime, RoundedCornerShape(19.dp)) else Modifier).padding(5.dp)) {
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).then(f.ground?.let { Modifier.background(it) } ?: Modifier.foil(foil)))
                }
                BoardText(name, 12f, RecapColors.Paper, weight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
            }
        }
    }
}

/** Dark invitation at the end of the free story. */
@Composable
internal fun ProTeaser(foil: State<Float>, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(RecapColors.Night).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp, 54.dp).graphicsLayer { rotationZ = 6f }.clip(RoundedCornerShape(9.dp)).foil(foil))
        Column(Modifier.weight(1f)) {
            BoardText(tr("نسختك الـ foil جاهزة", "Your foil version is ready"), 15f, RecapColors.Paper, lineHeight = 1.5f)
            BoardText(tr("سنتك يوم بيوم، وشهورك كلها، مع Pro", "Your year day by day, and every month, with Pro"), 13f, RecapColors.Paper, weight = FontWeight.Normal, lineHeight = 1.5f)
        }
        AppIconView(AppIcon.ChevronLeft, size = 20.dp, tint = RecapColors.Paper)
    }
}
