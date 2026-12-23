/**
 * RecapCalendar
 *
 * Small calendar maths for the recap (pure Kotlin, no java.time).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.domain.model

object RecapCalendar {
    fun isLeap(y: Int): Boolean = (y % 4 == 0 && y % 100 != 0) || y % 400 == 0

    fun daysIn(year: Int, month: Int): Int = when (month) { 2 -> if (isLeap(year)) 29 else 28; 4, 6, 9, 11 -> 30; else -> 31 }

    /** 0 = Saturday … 6 = Friday (the Egyptian week). */
    fun weekdayFromSaturday(year: Int, month: Int, day: Int): Int {
        // Sakamoto: 0 = Sunday
        val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
        val y = if (month < 3) year - 1 else year
        val sunday0 = (y + y / 4 - y / 100 + y / 400 + t[month - 1] + day) % 7
        return (sunday0 + 1) % 7
    }

    /** The month before, crossing the year. */
    fun previousMonth(month: Int): Int = if (month == 1) 12 else month - 1
}
