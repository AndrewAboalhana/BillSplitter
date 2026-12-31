/**
 * AnalysisUseCases — loading plus the two conclusions the screen draws. Both stay silent when there is too little data.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.domain.usecase

import com.billsplitter.app.feature.analysis.domain.model.Analysis
import com.billsplitter.app.feature.analysis.domain.model.AnalysisPeriod
import com.billsplitter.app.feature.analysis.domain.model.SpendReason
import com.billsplitter.app.feature.analysis.domain.model.SpendTrend
import com.billsplitter.app.feature.analysis.domain.repository.AnalysisRepository
import kotlin.math.abs

class GetAnalysisUseCase(private val repository: AnalysisRepository) {
    suspend operator fun invoke(period: AnalysisPeriod): Result<Analysis> = repository.analysis(period)
}

/** Total at the end of the period at today's pace, rounded to 50 pounds. Null before day 5, under 5 bills, or on the last day. */
class ForecastUseCase {
    operator fun invoke(a: Analysis): Long? {
        if (a.daysGone < 5 || a.bills < 5 || a.daysGone >= a.daysTotal || a.mineCents <= 0) return null
        return ((a.mineCents.toDouble() * a.daysTotal / a.daysGone + STEP / 2) / STEP).toLong() * STEP
    }

    private companion object { const val STEP = 5_000L }
}

/**
 * Splits the change into "spent more often" and "each time cost more" (the two parts add up to the difference).
 * A part under a fifth of the change isn't mentioned. Null with fewer than 3 bills on either side.
 */
class ExplainSpendingUseCase {
    operator fun invoke(a: Analysis): SpendReason? {
        if (a.bills < 3 || a.prevSameBills < 3 || a.prevSameCents <= 0) return null
        val diff = a.mineCents - a.prevSameCents
        val avg = a.mineCents / a.bills
        val prevAvg = a.prevSameCents / a.prevSameBills
        val oftenPart = (a.bills - a.prevSameBills) * prevAvg
        val eachPart = diff - oftenPart
        fun matters(part: Long) = part * diff > 0 && abs(part) * 5 >= abs(diff)
        val often = matters(oftenPart); val each = matters(eachPart)
        val trend = when {
            abs(diff) * 10 < a.prevSameCents -> SpendTrend.Steady
            diff > 0 -> if (often && each) SpendTrend.BothUp else if (often) SpendTrend.MoreTimes else SpendTrend.HigherEach
            else -> if (often && each) SpendTrend.BothDown else if (often) SpendTrend.FewerTimes else SpendTrend.LowerEach
        }
        return SpendReason(trend, diff, a.bills, a.prevSameBills, avg, prevAvg)
    }
}
