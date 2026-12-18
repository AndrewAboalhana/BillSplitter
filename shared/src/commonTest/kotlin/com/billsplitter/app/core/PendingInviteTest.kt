/**
 * PendingInviteTest
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core

import com.billsplitter.app.core.deeplink.PendingInvite
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PendingInviteTest {
    @Test fun codePastedAsNameIsDetected() {
        val p = PendingInvite()
        assertTrue(p.offerIfCode(" k7m2-9qxp4a "))
        assertEquals("K7M29QXP4A", p.code.value)
    }

    @Test fun realNamesAreNotCodes() {
        val p = PendingInvite()
        assertFalse(p.offerIfCode("رحلة الساحل"))
        assertFalse(p.offerIfCode("Beach trip"))
        assertFalse(p.offerIfCode("Friends"))
        assertEquals(null, p.code.value)
    }
}
