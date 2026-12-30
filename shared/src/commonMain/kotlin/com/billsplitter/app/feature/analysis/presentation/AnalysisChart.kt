/**
 * AnalysisChart — running total of this period over the previous one, with the forecast dotted. Day 1 is on the reading side (right in Arabic).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.groupedCents
import com.billsplitter.app.core.ui.shortDay
import com.billsplitter.app.feature.analysis.domain.model.Analysis
import com.billsplitter.app.feature.analysis.domain.model.AnalysisPeriod
import com.billsplitter.app.feature.analysis.domain.model.DaySpend

/** Running totals as (day, cents), starting at zero and ending on [lastDay]. */
internal fun runningTotal(days: List<DaySpend>, lastDay: Int): List<Pair<Int, Long>> {
    var sum = 0L
    val points = mutableListOf(0 to 0L)
    days.sortedBy { it.day }.forEach { d -> sum += d.cents; points += d.day.coerceIn(1, lastDay) to sum }
    if (points.last().first < lastDay) points += lastDay to sum
    return points
}

@Composable
internal fun AnalysisChart(a: Analysis, forecastCents: Long?) {
    val now = runningTotal(a.days, a.daysGone)
    val before = if (a.prevCents > 0) runningTotal(a.prevLine, a.prevDays) else emptyList()
    val top = maxOf(now.last().second, before.lastOrNull()?.second ?: 0L, forecastCents ?: 0L, 1L)
    val span = maxOf(a.daysTotal, 2)
    Canvas(
        Modifier.fillMaxWidth().height(132.dp).semantics {
            contentDescription = tr("نصيبك المتراكم: ${pounds(a.mineCents)}", "Your running total: ${pounds(a.mineCents)}")
        },
    ) {
        val pad = 6.dp.toPx(); val base = size.height - 4.dp.toPx(); val high = 10.dp.toPx()
        fun at(day: Int, cents: Long, days: Int): Offset {
            val x = pad + (size.width - 2 * pad) * (day.toFloat() / days).coerceIn(0f, 1f)
            return Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - x else x, base - (base - high) * (cents.toFloat() / top))
        }
        fun line(points: List<Offset>) = Path().apply { points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        drawLine(AppColors.HeroAxis, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
        val pts = now.map { (d, c) -> at(d, c, span) }
        drawPath(line(pts).apply { lineTo(pts.last().x, base); lineTo(pts.first().x, base); close() }, AppColors.Action.copy(alpha = 0.1f))
        if (before.isNotEmpty()) drawPath(line(before.map { (d, c) -> at(d, c, a.prevDays) }), AppColors.HeroLine, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val end = pts.last()
        if (forecastCents != null) {
            val goal = at(span, forecastCents, span)
            drawLine(AppColors.Action, end, goal, 2.5.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 7.dp.toPx())))
            drawCircle(AppColors.Hero, 4.dp.toPx(), goal); drawCircle(AppColors.Action, 4.dp.toPx(), goal, style = Stroke(2.dp.toPx()))
        }
        drawPath(line(pts), AppColors.Action, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(AppColors.Hero, 7.5.dp.toPx(), end); drawCircle(AppColors.Action, 5.dp.toPx(), end)
    }
    val style = MaterialTheme.typography.bodySmall.copy(color = AppColors.HeroInk2, fontSize = 12.sp)
    val month = a.period == AnalysisPeriod.Month
    val pos = a.daysGone.toFloat() / span
    BoxWithConstraints(Modifier.fillMaxWidth().height(20.dp)) {
        val w = 110.dp
        // offset() follows the layout direction, so this is the reading side in both languages. Edge labels give way to "today".
        if (pos > 0.3f) Text(if (month) "1" else shortDay(a.from, monthOnly = true), Modifier.align(Alignment.CenterStart), style = style)
        if (pos < 0.7f) Text(if (month) a.daysTotal.toString() else shortDay(lastMonthIso(a), monthOnly = true), Modifier.align(Alignment.CenterEnd), style = style)
        Text(
            if (month) tr("النهارده ${a.daysGone}", "Today ${a.daysGone}") else tr("النهارده", "Today"),
            Modifier.align(Alignment.CenterStart).offset(x = (maxWidth * pos - w / 2).coerceIn(0.dp, maxWidth - w)).width(w),
            style = style.copy(color = AppColors.Action),
            textAlign = when { maxWidth * pos < w / 2 -> TextAlign.Start; maxWidth * pos > maxWidth - w / 2 -> TextAlign.End; else -> TextAlign.Center },
        )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Legend(AppColors.Action, AnalysisCopy.current(a), style)
        if (before.isNotEmpty()) Legend(AppColors.HeroLine, AnalysisCopy.previous(a) + tr("، قفل على ", ", ended at ") + a.prevCents.groupedCents(whole = true), style)
    }
}

private fun lastMonthIso(a: Analysis): String = if (a.period == AnalysisPeriod.Year) a.from.take(4) + "-12-01" else a.today

@Composable
private fun Legend(color: Color, text: String, style: androidx.compose.ui.text.TextStyle) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.width(14.dp).height(3.dp).clip(CircleShape).background(color))
        Text(text, style = style, maxLines = 1)
    }
}
