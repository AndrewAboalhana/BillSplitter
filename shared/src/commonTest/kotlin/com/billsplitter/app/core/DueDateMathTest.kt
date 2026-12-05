package com.billsplitter.app.core

import com.billsplitter.app.core.ui.nextMonthDayIso
import com.billsplitter.app.core.ui.nextWeekdayIso
import kotlin.test.Test
import kotlin.test.assertEquals

class DueDateMathTest {
    // 2026-12-05 12:00 UTC is a Saturday.
    private val sat = 1796472000000L

    @Test fun nextWeekday() {
        assertEquals("2026-12-11", nextWeekdayIso(sat, 5)) // Friday
        assertEquals("2026-12-06", nextWeekdayIso(sat, 0)) // Sunday
        assertEquals("2026-12-12", nextWeekdayIso(sat, 6)) // same weekday -> next week
    }

    @Test fun nextMonthDay() {
        assertEquals("2026-12-15", nextMonthDayIso(sat, 15))
        assertEquals("2027-01-01", nextMonthDayIso(sat, 1)) // already past this month, across the year
        assertEquals("2027-01-05", nextMonthDayIso(sat, 5)) // today -> next month
    }
}
