/**
 * I18nTest
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.i18n

import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class I18nTest {
    @AfterTest fun reset() { I18n.lang = AppLanguage.Ar }

    @Test fun arabicIsTheDefault() {
        assertEquals("تم", tr("تم", "Done"))
        assertTrue(I18n.isRtl)
    }

    @Test fun englishSwitchesTextAndDirection() {
        I18n.lang = AppLanguage.En
        assertEquals("Done", tr("تم", "Done"))
        assertFalse(I18n.isRtl)
    }

    @Test fun placeholdersSurviveInBothLanguages() {
        val n = 3
        assertEquals("3 أصناف", tr("$n أصناف", "$n items"))
        I18n.lang = AppLanguage.En
        assertEquals("3 items", tr("$n أصناف", "$n items"))
    }
}
