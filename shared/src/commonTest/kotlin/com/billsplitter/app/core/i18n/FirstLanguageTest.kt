/**
 * FirstLanguageTest
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.i18n

import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

class FirstLanguageTest {
    @Test
    fun followsThePhone() {
        assertEquals(AppLanguage.Ar, firstLanguageFor("ar", "US"))
        assertEquals(AppLanguage.Ar, firstLanguageFor("en", "EG"))
        assertEquals(AppLanguage.En, firstLanguageFor("en", "US"))
        assertEquals(AppLanguage.En, firstLanguageFor("fr", "FR"))
        assertEquals(AppLanguage.En, firstLanguageFor("en", ""))
    }
}
