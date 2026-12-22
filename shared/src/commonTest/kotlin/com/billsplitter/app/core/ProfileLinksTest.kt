/**
 * ProfileLinksTest
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core

import com.billsplitter.app.core.deeplink.ProfileLinks
import com.billsplitter.app.feature.profile.presentation.monthDiffPercent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileLinksTest {
    @Test fun parsesAllForms() {
        assertEquals("andrew", ProfileLinks.parse("billsplitter://u/Andrew"))
        assertEquals("andrew_1", ProfileLinks.parse("https://andrewaboalhana.github.io/BillSplitter/u.html?u=andrew_1"))
        assertEquals("karim", ProfileLinks.parse("https://split.app/u/karim"))
    }
    @Test fun rejectsOthers() {
        assertNull(ProfileLinks.parse("billsplitter://join/K7M29QXP4A"))
        assertNull(ProfileLinks.parse("billsplitter://u/ab"))
        assertNull(ProfileLinks.parse("http://evil.com/u/andrew"))
    }
    @Test fun usernameRules() {
        assertTrue(ProfileLinks.isValidUsername("a_b9"))
        assertFalse(ProfileLinks.isValidUsername("أندرو"))
        assertFalse(ProfileLinks.isValidUsername("this_is_way_too_long_name"))
    }
    @Test fun monthDiff() {
        assertNull(monthDiffPercent(100, 0))
        assertEquals(-12, monthDiffPercent(88, 100))
        assertEquals(50, monthDiffPercent(150, 100))
    }
}
