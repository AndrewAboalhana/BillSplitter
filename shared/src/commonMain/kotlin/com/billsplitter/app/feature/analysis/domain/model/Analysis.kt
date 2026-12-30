/**
 * Analysis — a person's own spending over a period. Money is integer cents, EGP only, days are Cairo days.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.domain.model

enum class AnalysisPeriod(val key: String) { Month("month"), Quarter("quarter"), Year("year") }

/** [day] is 1-based inside its period; [cents] = spent that day. */
data class DaySpend(val day: Int, val cents: Long)

/** What I paid in my groups vs my share there, for expenses of the period. */
data class GroupsPart(val paidCents: Long, val shareCents: Long)

data class AnalysisBill(val title: String, val day: String, val cents: Long, val inGroup: Boolean)

/** [key] = SpendCategory key. */
data class CategorySpend(val key: String, val cents: Long)

/** [baseCents] = my total on the bills that had service or VAT. */
data class TaxSpend(val serviceCents: Long, val vatCents: Long, val baseCents: Long) {
    val totalCents: Long get() = serviceCents + vatCents
    /** Pounds of every 100. */
    val perHundred: Int get() = if (baseCents <= 0) 0 else ((totalCents * 100 + baseCents / 2) / baseCents).toInt()
}

data class PricePoint(val day: String, val cents: Long)

/** An item that got pricier at the same place. [extraCents] = what the rise cost me this period. */
data class PriceRise(
    val item: String, val category: String, val place: String, val oldCents: Long, val oldDay: String, val newCents: Long, val newDay: String,
    val times: Int, val extraCents: Long, val history: List<PricePoint>,
) {
    val percent: Int get() = if (oldCents <= 0) 0 else (((newCents - oldCents) * 100 + oldCents / 2) / oldCents).toInt()
}

data class Analysis(
    val period: AnalysisPeriod, val isPro: Boolean,
    /** ISO first day of the period, and today. */
    val from: String, val today: String,
    val daysTotal: Int, val daysGone: Int, val prevDays: Int,
    val mineCents: Long, val bills: Int,
    val prevCents: Long,
    /** Previous period up to the same day. */
    val prevSameCents: Long, val prevSameBills: Int,
    val days: List<DaySpend> = emptyList(), val prevLine: List<DaySpend> = emptyList(),
    val groups: GroupsPart? = null, val list: List<AnalysisBill> = emptyList(),
    val categories: List<CategorySpend> = emptyList(), val tax: TaxSpend? = null, val price: PriceRise? = null,
    /** Free account with something behind the lock. */
    val locked: Boolean = false,
)

enum class SpendTrend { MoreTimes, HigherEach, BothUp, FewerTimes, LowerEach, BothDown, Steady }

/** Why the total moved compared with the same point of the previous period. */
data class SpendReason(val trend: SpendTrend, val diffCents: Long, val times: Int, val prevTimes: Int, val averageCents: Long, val prevAverageCents: Long)
