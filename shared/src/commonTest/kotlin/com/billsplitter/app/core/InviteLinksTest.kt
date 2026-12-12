/**
 * InviteLinksTest
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core

import com.billsplitter.app.core.deeplink.InviteLinks
import com.billsplitter.app.core.ui.formatCents
import com.billsplitter.app.core.ui.toCentsOrZero
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InviteLinksTest {
    @Test fun parsesAllLinkShapes() {
        assertEquals("K7M29QXP4A", InviteLinks.parse("billsplitter://join/K7M2-9QXP4A"))
        assertEquals("K7M29QXP4A", InviteLinks.parse("https://andrewaboalhana.github.io/BillSplitter/join.html?c=k7m29qxp4a"))
        assertEquals("K7M29QXP4A", InviteLinks.parse("https://example.com/join/K7M29QXP4A"))
    }

    @Test fun rejectsGarbage() {
        assertNull(InviteLinks.parse("https://example.com/other"))
        assertNull(InviteLinks.parse("billsplitter://join/SHORT"))
        assertNull(InviteLinks.parse("http://evil/join/K7M29QXP4A?x=1")) // plain http is not an accepted web link
        assertNull(InviteLinks.parse(""))
    }

    @Test fun webLinkRoundTrips() {
        assertEquals("K7M29QXP4A", InviteLinks.parse(InviteLinks.webLink("K7M2-9QXP4A")))
    }

    @Test fun displayGroupsCode() = assertEquals("K7M2-9QXP4A", InviteLinks.display("k7m29qxp4a"))

    @Test fun centsFormatting() {
        assertEquals("12.50", 1250L.formatCents())
        assertEquals("-0.05", (-5L).formatCents())
        assertEquals(2550L, "25.5".toCentsOrZero())
        assertEquals(2500L, "٢٥".toCentsOrZero())
    }
}
