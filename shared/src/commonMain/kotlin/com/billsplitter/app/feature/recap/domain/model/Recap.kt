/**
 * Recap
 *
 * «قسمتك»: one computed year or month. Pro-only fields stay empty for Free (the server strips them).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.domain.model

/** [month] null = the whole year. */
data class RecapPeriod(val year: Int, val month: Int? = null) {
    /** Remote switch that opens this kind of recap. */
    val flag: String get() = if (month == null) com.billsplitter.app.feature.update.domain.model.Flags.RECAP_YEAR else com.billsplitter.app.feature.update.domain.model.Flags.RECAP_MONTH
}

data class RecapCount(val name: String, val count: Int)

/** One Cairo day ("lit" = at least one bill). */
data class RecapDay(val month: Int, val day: Int, val bills: Int)

data class RecapMonth(val bills: Int, val cents: Long)

enum class RecapPersona(val key: String) {
    Bank("bank"), Settler("settler"), Host("host"), Night("night"), Regular("regular"), Duo("duo"), Fair("fair");

    companion object { fun of(key: String?): RecapPersona = entries.firstOrNull { it.key == key } ?: Fair }
}

data class Recap(
    val period: RecapPeriod,
    val isPro: Boolean,
    val name: String,
    val username: String?,
    val bills: Int,
    /** Below this the story is not shown ("2 more to go"). */
    val minBills: Int,
    /** Everyone except me. */
    val people: Int,
    val groupBills: Int,
    val firstPayer: Int,
    val settled: Int,
    val biggestTable: Int,
    val litDays: Int,
    val persona: RecapPersona,
    val partner: RecapCount?,
    val place: RecapCount?,
    val days: List<RecapDay> = emptyList(),
    // Pro
    val streakWeeks: Int = 0,
    val mineCents: Long = 0,
    val bestDay: RecapDay? = null,
    val bestDayTitle: String = "",
    val prevBills: Int? = null,
    /** 12 rows, January first (empty for Free). */
    val months: List<RecapMonth> = emptyList(),
    val topPeople: List<RecapCount> = emptyList(),
    /** Joined after January and hasn't missed a month since: name + first month. */
    val newcomer: Pair<String, Int>? = null,
) {
    val isReady: Boolean get() = bills >= minBills
}

/** A Home entry: [need] > 0 = not ready yet (progress card). */
data class RecapCard(val period: RecapPeriod, val bills: Int, val need: Int, val isPro: Boolean)
