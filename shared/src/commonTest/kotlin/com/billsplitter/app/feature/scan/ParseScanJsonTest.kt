package com.billsplitter.app.feature.scan

import com.billsplitter.app.feature.scan.data.repository.parseScanJson
import com.billsplitter.app.feature.scan.domain.model.ScanException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ParseScanJsonTest {
    @Test
    fun parsesPlainJson() {
        val r = parseScanJson("""{"currency":"EGP","items":[{"name":"شاي","price":25.5}],"serviceRate":12,"vatRate":14}""")
        assertEquals(1, r.items.size)
        assertEquals(25.5, r.items[0].price)
        assertEquals(12.0, r.serviceRate)
        assertEquals("EGP", r.currency)
    }

    @Test
    fun stripsMarkdownFencesAndChatter() {
        val raw = "Here you go:\n```json\n{\"items\":[{\"name\":\"a\",\"price\":\"10\"}]}\n```"
        val r = parseScanJson(raw)
        assertEquals(10.0, r.items.single().price)
        assertEquals(null, r.serviceRate)
    }

    @Test
    fun throwsArabicMessageWhenNoJson() {
        val e = assertFailsWith<ScanException> { parseScanJson("sorry I cannot") }
        assertEquals("الـ AI مردش JSON صح", e.message)
    }
}
