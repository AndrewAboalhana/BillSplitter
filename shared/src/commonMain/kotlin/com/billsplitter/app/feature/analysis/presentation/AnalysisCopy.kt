/**
 * AnalysisCopy — period names and the sentence that explains the change.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.presentation

import androidx.compose.runtime.getValue
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.currencyName
import com.billsplitter.app.core.ui.groupedCents
import com.billsplitter.app.core.ui.shortDay
import com.billsplitter.app.feature.analysis.domain.model.Analysis
import com.billsplitter.app.feature.analysis.domain.model.AnalysisPeriod
import com.billsplitter.app.feature.analysis.domain.model.SpendReason
import com.billsplitter.app.feature.analysis.domain.model.SpendTrend

internal fun pounds(cents: Long): String = tr("${cents.groupedCents(whole = true)} ${currencyName("EGP")}", "EGP ${cents.groupedCents(whole = true)}")

object AnalysisCopy {
    fun periodName(p: AnalysisPeriod) = when (p) { AnalysisPeriod.Month -> tr("الشهر", "Month"); AnalysisPeriod.Quarter -> tr("3 شهور", "3 months"); AnalysisPeriod.Year -> tr("السنة", "Year") }

    /** Legend: this period / the one before it. */
    fun current(a: Analysis) = when (a.period) { AnalysisPeriod.Month -> shortDay(a.from, monthOnly = true); AnalysisPeriod.Quarter -> tr("آخر 3 شهور", "Last 3 months"); AnalysisPeriod.Year -> a.from.take(4) }

    fun previous(a: Analysis) = when (a.period) {
        AnalysisPeriod.Month -> (a.from.substring(5, 7).toInt() - 1).let { m -> shortDay("2000-${(if (m == 0) 12 else m).toString().padStart(2, '0')}-01", monthOnly = true) }
        AnalysisPeriod.Quarter -> tr("الـ 3 اللي قبلهم", "the 3 before")
        AnalysisPeriod.Year -> (a.from.take(4).toInt() - 1).toString()
    }

    fun paceLine(p: AnalysisPeriod) = when (p) {
        AnalysisPeriod.Month, AnalysisPeriod.Quarter -> tr("بمعدلك ده هتقفل الشهر على حوالي ", "At this pace you'll end the month near ")
        AnalysisPeriod.Year -> tr("بمعدلك ده هتقفل السنة على حوالي ", "At this pace you'll end the year near ")
    }

    /** "Times" and not "outings": rent and fuel are in here too. */
    fun reason(r: SpendReason): String {
        val d = pounds(kotlin.math.abs(r.diffCents))
        return when (r.trend) {
            SpendTrend.MoreTimes -> tr("صرفك زاد $d علشان صرفت مرات أكتر، مش علشان المرة غليت", "You spent $d more because you spent more often, not because each time cost more")
            SpendTrend.HigherEach -> tr("صرفك زاد $d علشان المرة الواحدة بقت أغلى، مش علشان المرات زادت", "You spent $d more because each time cost more, not because you spent more often")
            SpendTrend.BothUp -> tr("صرفك زاد $d: المرات زادت، والمرة نفسها بقت أغلى", "You spent $d more: more often, and more each time")
            SpendTrend.FewerTimes -> tr("وفّرت $d علشان صرفت مرات أقل", "You saved $d by spending less often")
            SpendTrend.LowerEach -> tr("وفّرت $d علشان المرة الواحدة بقت أرخص", "You saved $d because each time cost less")
            SpendTrend.BothDown -> tr("وفّرت $d: مرات أقل، والمرة نفسها أرخص", "You saved $d: less often, and less each time")
            SpendTrend.Steady -> tr("صرفك ثابت تقريباً، زي نفس الوقت من الفترة اللي فاتت", "Your spending is steady, about the same as this time last period")
        }
    }

    fun comparedWith(p: AnalysisPeriod) = when (p) {
        AnalysisPeriod.Month -> tr("مقارنة بنفس اليوم من الشهر اللي فات", "Compared with the same day last month")
        AnalysisPeriod.Quarter -> tr("مقارنة بنفس الوقت من الـ 3 شهور اللي قبلهم", "Compared with the same point of the 3 months before")
        AnalysisPeriod.Year -> tr("مقارنة بنفس اليوم من السنة اللي فاتت", "Compared with the same day last year")
    }
}
