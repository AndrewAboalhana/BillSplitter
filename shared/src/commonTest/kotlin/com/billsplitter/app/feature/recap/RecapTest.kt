/**
 * RecapTest — parsing, page order (skips empty pages, Free vs Pro), calendar maths, Arabic counted nouns.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap

import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.feature.recap.data.parseRecap
import com.billsplitter.app.feature.recap.domain.model.RecapCalendar
import com.billsplitter.app.feature.recap.domain.model.RecapPage
import com.billsplitter.app.feature.recap.domain.model.RecapPersona
import com.billsplitter.app.feature.recap.domain.model.recapPages
import com.billsplitter.app.feature.recap.presentation.RecapCopy
import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RecapTest {
    @AfterTest fun reset() { I18n.lang = AppLanguage.Ar }

    private fun parse(s: String) = parseRecap(Json.parseToJsonElement(s) as JsonObject)

    private val free = """{"year":2026,"month":null,"pro":false,"bills":47,"min_bills":5,"name":"Andrew","username":null,"people":17,"group_bills":45,"first_payer":31,
        "settled":2,"table":5,"days":44,"persona":"bank","partner":{"name":"Karim","count":23},"place":null}"""

    @Test fun freeYearSkipsPagesWithoutData() {
        val r = parse(free)
        assertEquals(RecapPersona.Bank, r.persona)
        assertEquals(listOf(RecapPage.YearIntro, RecapPage.YearPie, RecapPage.YearPartner, RecapPage.YearPersona, RecapPage.YearShare), recapPages(r))
    }

    @Test fun proMonthHasAlbumAndParsesDays() {
        val r = parse("""{"year":2026,"month":12,"pro":true,"bills":9,"min_bills":3,"persona":"settler","day_list":[{"d":"2026-12-02","n":1}],
            "best_day":{"d":"2026-12-22","n":2,"title":"زوبا"},"prev_bills":3,"mine_cents":184000,"months":[{"n":2,"cents":62000}]}""")
        assertEquals(listOf(RecapPage.ProMonth, RecapPage.ProAlbum), recapPages(r))
        assertEquals(2, r.days.single().day)
        assertEquals("٩ خروجات، ٦ أكتر من نوفمبر", RecapCopy.monthCompare(r))
        assertEquals("التلات ٢٢ في زوبا", RecapCopy.monthNight(r))
    }

    @Test fun notReadyHasNoPages() = assertTrue(recapPages(parse("""{"year":2026,"bills":4,"min_bills":5}""")).isEmpty())

    @Test fun yearAndMonthHaveTheirOwnFlag() {
        assertEquals("recap_year", com.billsplitter.app.feature.recap.domain.model.RecapPeriod(2026).flag)
        assertEquals("recap_month", com.billsplitter.app.feature.recap.domain.model.RecapPeriod(2026, 12).flag)
    }

    @Test fun calendar() {
        assertEquals(3, RecapCalendar.weekdayFromSaturday(2026, 12, 1)) // Tuesday
        assertEquals(5, RecapCalendar.weekdayFromSaturday(2026, 10, 22)) // Thursday
        assertEquals(29, RecapCalendar.daysIn(2028, 2))
        assertFalse(RecapCalendar.isLeap(2100))
    }

    @Test fun countedNouns() {
        assertEquals("فاتورتين", RecapCopy.bills(2))
        assertEquals("٤ فواتير", RecapCopy.bills(4))
        assertEquals("٤٧ فاتورة", RecapCopy.bills(47))
        assertEquals("١٨٬٤٦٠", RecapCopy.amount(18460))
        I18n.lang = AppLanguage.En
        assertEquals("1 bill", RecapCopy.bills(1))
        assertEquals("18,460", RecapCopy.amount(18460))
    }
}
