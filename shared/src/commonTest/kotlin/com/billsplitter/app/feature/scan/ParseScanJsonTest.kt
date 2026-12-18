/**
 * ParseScanJsonTest
 *
 * Created by Andrew Abo Alhana — AA
 */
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
    fun readsQuantityDefaultingToOne() {
        val r = parseScanJson("""{"items":[{"name":"Nachos","qty":5,"price":250},{"name":"Tea","price":20},{"name":"X","qty":0,"price":1}]}""")
        assertEquals(5, r.items[0].qty)
        assertEquals(250.0, r.items[0].price)
        assertEquals(1, r.items[1].qty)
        assertEquals(1, r.items[2].qty)
    }

    @Test
    fun fixesQuantityReadFromTheWrongRow() {
        // The AI put the "4" of the next row on a 29 × 1 line; unit 29 and total 29 say qty 1.
        val r = parseScanJson("""{"items":[{"name":"Sawabe","qty":4,"unitPrice":29,"price":29},{"name":"Foul","qty":1,"unitPrice":24,"price":96}]}""")
        assertEquals(1, r.items[0].qty)
        assertEquals(4, r.items[1].qty)
        // Missed qty: unit 30, total 90 → 3.
        assertEquals(3, parseScanJson("""{"items":[{"name":"F","qty":1,"unitPrice":30,"price":90}]}""").items[0].qty)
    }

    @Test
    fun readsMerchantAndIgnoresBlank() {
        val r = parseScanJson("""{"merchant":"  Zooba  ","items":[{"name":"a","price":5}]}""")
        assertEquals("Zooba", r.merchant)
        assertEquals(null, parseScanJson("""{"merchant":"","items":[]}""").merchant)
        assertEquals(null, parseScanJson("""{"items":[]}""").merchant)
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

    @Test
    fun parsesDeliveryDiscountTipAndDeposit() {
        val r = parseScanJson("""{"items":[],"serviceRate":0,"vatRate":14,"delivery":30,"discount":10,"discountPercent":true,"tip":"5","tipPercent":false,"deposit":100}""")
        assertEquals(30.0, r.delivery); assertEquals(10.0, r.discount); assertEquals(true, r.discountPercent)
        assertEquals(5.0, r.tip); assertEquals(false, r.tipPercent); assertEquals(100.0, r.deposit)
        assertEquals(14.0, r.toDetected().vatRate)
    }

    @Test
    fun oldReplyWithoutExtrasStillParses() {
        val r = parseScanJson("""{"items":[{"name":"a","price":1}],"serviceRate":12,"vatRate":14}""")
        assertEquals(null, r.delivery); assertEquals(false, r.discountPercent)
    }
}

/** The client copy of the prompt asks for qty + line totals (the Edge Function copy must say the same). */
class ReceiptPromptTest {
    @Test
    fun promptAsksForQuantityAndLineTotal() {
        val p = com.billsplitter.app.feature.scan.data.source.EXTRACT_PROMPT
        kotlin.test.assertTrue("\"qty\"" in p)
        kotlin.test.assertTrue("line total" in p)
    }

    @Test
    fun serviceFeePrintedAsAmountBecomesRate() {
        // Talabat-style: subtotal 640, "Service fee EGP 29.99", no % printed.
        val r = parseScanJson("""{"items":[{"name":"Fries","qty":4,"unitPrice":50,"price":200},{"name":"Meal","qty":1,"unitPrice":160,"price":160},{"name":"Meal","qty":2,"unitPrice":140,"price":280}],"serviceRate":0,"serviceAmount":29.99,"vatRate":0,"delivery":0}""")
        val svc = r.serviceRate!!
        assertEquals(29.99, 640.0 * svc / 100.0, 0.01)
        assertEquals(0.0, r.vatRate)
    }

    @Test
    fun printedRateWinsOverAmount() {
        val r = parseScanJson("""{"items":[{"name":"A","price":100}],"serviceRate":12,"serviceAmount":12}""")
        assertEquals(12.0, r.serviceRate)
    }
}
