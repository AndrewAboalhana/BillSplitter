/**
 * RecapMonthPages — a month (Free WrapM1, Pro WrapM2) and the stamps album (WrapM3).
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.RecapColors
import com.billsplitter.app.feature.profile.presentation.localDigits
import com.billsplitter.app.feature.recap.domain.model.Recap
import com.billsplitter.app.feature.recap.domain.model.RecapCalendar

@Composable
internal fun BoxScope.MonthPage(r: Recap, layer: GraphicsLayer, onIntent: (RecapIntent) -> Unit) {
    val m = r.period.month ?: return
    val mark = rememberTextMeasurer().measure("split.", smallStyle(22f, RecapColors.Ink, FontWeight.Bold).copy(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr))
    // Everything but the button is what gets shared.
    Box(Modifier.fillMaxSize().padding(bottom = 90.dp).recordStory(layer, RecapColors.Sky, mark)) {
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 84.dp)) {
            BoardText(RecapCopy.month(m), fitSize(RecapCopy.month(m), 74f, 7, 58f), RecapColors.Ink, lineHeight = 1.15f, maxLines = 1)
            BoardText(
                tr("${RecapCopy.outings(r.bills)} في ${localDigits(RecapCalendar.daysIn(r.period.year, m))} يوم", "${RecapCopy.outings(r.bills)} in ${RecapCalendar.daysIn(r.period.year, m)} days"),
                22f, RecapColors.Ink, Modifier.padding(top = 10.dp, bottom = 26.dp), weight = FontWeight.SemiBold,
            )
            MonthGrid(r, RecapColors.SkyRing, RecapColors.Ink, RecapColors.Orange)
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp)) {
            r.partner?.let { FactRow(tr("أكتر حد معاك", "Most with you"), it.name, RecapColors.Ink, RecapColors.Ink) }
            r.place?.let { FactRow(tr("المكان", "The place"), it.name, RecapColors.Ink, RecapColors.Ink) }
            FactRow(tr("لقب الشهر", "Title of the month"), RecapCopy.personaTitle(r.persona), RecapColors.Ink, RecapColors.Ink)
        }
    }
    BoardButton(tr("شارك ${RecapCopy.month(m)}", "Share ${RecapCopy.month(m)}"), RecapColors.Ink, RecapColors.Sky, Modifier.align(Alignment.BottomCenter).padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) { onIntent(RecapIntent.ShareClicked) }
}

@Composable
internal fun BoxScope.ProMonthPage(r: Recap, foil: State<Float>) {
    val m = r.period.month ?: return
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 80.dp)) {
        BoardText(RecapCopy.month(m), fitSize(RecapCopy.month(m), 78f, 7, 58f), RecapColors.Paper, Modifier.foilMask(foil), maxLines = 1)
        BoardText(RecapCopy.monthCompare(r), 20f, RecapColors.Paper, Modifier.padding(top = 4.dp, bottom = 24.dp), weight = FontWeight.SemiBold)
        MonthGrid(r, RecapColors.NightRing, RecapColors.Forest, RecapColors.Lime, foil)
    }
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 26.dp)) {
        val ink = RecapColors.Paper; val line = RecapColors.NightLine
        r.partner?.let { FactRow(tr("أكتر حد معاك", "Most with you"), "${it.name}${tr("، ", ", ")}${RecapCopy.times(it.count)}", ink, line) }
        RecapCopy.monthNight(r)?.let { FactRow(tr("ليلة الشهر", "Night of the month"), it, ink, line, valueSize = 19f) }
        FactRow(tr("لقب الشهر", "Title of the month"), RecapCopy.personaTitle(r.persona), ink, line)
        FactRow(tr("نصيبك", "Your share"), "${RecapCopy.amount(r.mineCents / 100)} ${tr("ج.م", "EGP")}", ink, line, lock = true)
        BoardText(tr("ليك إنت بس، ومش بتتشارك", "Only you see this. It is never shared"), 12f, RecapColors.NightText, weight = FontWeight.Normal)
    }
}

/** One stamp per month with at least 3 bills (same rule as the monthly recap); the open month sits on foil. */
@Composable
internal fun BoxScope.ProAlbumPage(r: Recap, foil: State<Float>, layer: GraphicsLayer, onIntent: (RecapIntent) -> Unit) {
    val current = r.period.month ?: 12
    val got = r.months.map { it.bills >= STAMP_MIN }
    val n = got.count { it }
    val mark = rememberTextMeasurer().measure("split.", smallStyle(22f, RecapColors.Paper, FontWeight.Bold).copy(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr))
    Column(Modifier.fillMaxWidth().recordStory(layer, RecapColors.Night, mark).padding(start = 20.dp, end = 20.dp, top = 82.dp)) {
        BoardText(tr("${localDigits(n)} من ١٢", "$n of 12"), 40f, RecapColors.Paper, Modifier.padding(horizontal = 4.dp))
        BoardText(
            if (n == 12) tr("ختم ${RecapCopy.month(current)} قفّل ألبوم ${localDigits(r.period.year)}.", "${RecapCopy.month(current)}'s stamp completed the ${r.period.year} album.")
            else tr("ختم ${RecapCopy.month(current)} نزل في ألبوم ${localDigits(r.period.year)}.", "${RecapCopy.month(current)}'s stamp is in the ${r.period.year} album."),
            17f, RecapColors.NightText, Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 18.dp), weight = FontWeight.Normal,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until 4) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (col in 0 until 3) {
                    val m = row * 3 + col + 1
                    val here = m == current; val on = got.getOrElse(m - 1) { false }
                    Column(
                        Modifier.weight(1f).zIndex(if (here) 1f else 0f)
                            .graphicsLayer { if (here) { rotationZ = -4f; scaleX = 1.08f; scaleY = 1.08f } }
                            .height(118.dp).clip(RoundedCornerShape(20.dp)).then(if (here) Modifier.foil(foil) else Modifier.background(RecapColors.NightTile)),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Canvas(Modifier.size(70.dp).graphicsLayer { alpha = if (on || here) 1f else 0.16f }) {
                            if (here) drawStamp(m, RecapColors.Forest, RecapColors.Night)
                            else if (on) drawStamp(m, RecapColors.Glints[(m - 1) % 6], RecapColors.Glints[(m + 2) % 6])
                            else drawStamp(m, RecapColors.NightText, RecapColors.NightText)
                        }
                        Spacer(Modifier.height(4.dp))
                        BoardText(RecapCopy.month(m), 13f, if (here) RecapColors.Forest else if (on) RecapColors.Paper else RecapColors.NightText, weight = if (here) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }
    }
    BoardButton(tr("شارك الألبوم", "Share the album"), RecapColors.Lime, RecapColors.Forest, Modifier.align(Alignment.BottomCenter).padding(start = 20.dp, end = 20.dp, bottom = 24.dp), foil = foil) { onIntent(RecapIntent.ShareClicked) }
}

private const val STAMP_MIN = 3
