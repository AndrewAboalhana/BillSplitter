/**
 * AdjustmentsTest
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill

import com.billsplitter.app.feature.bill.domain.model.Adjustment
import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AdjustmentsTest {
    private val calc = CalculateSharesUseCase()
    private val a = Person("a", "A", "x", 0)
    private val b = Person("b", "B", "y", 1)
    private fun near(e: Double, v: Double) = assertTrue(abs(e - v) < 1e-9, "expected $e got $v")

    // a: 100 alone, b: 100 alone
    private val base = Bill(
        items = listOf(BillItem("1", "x", 100.0), BillItem("2", "y", 100.0)),
        people = listOf(a, b),
        assignments = mapOf("1" to setOf("a"), "2" to setOf("b")),
        serviceRate = 10.0, vatRate = 14.0,
    )

    @Test fun noAdjustmentsKeepsOldFormula() {
        val t = calc.totals(base)
        near(200.0, t.net); near(20.0, t.service); near(30.8, t.vat); near(250.8, t.total)
        near(125.4, calc(base)[0].total)
    }

    @Test fun togglingTaxAndServiceOff() {
        val t = calc.totals(base.copy(serviceOn = false, vatOn = false))
        near(200.0, t.total)
        val onlyVat = calc.totals(base.copy(serviceOn = false))
        near(228.0, onlyVat.total)
    }

    @Test fun percentDiscountComesBeforeServiceAndVat() {
        val bill = base.copy(discount = Adjustment(on = true, value = 10.0, percent = true))
        val t = calc.totals(bill)
        near(20.0, t.discount); near(225.72, t.total) // (180 + 18) * 1.14 ... = 180*1.1*1.14
        near(112.86, calc(bill)[0].total)
    }

    @Test fun fixedDiscountIsSplitByShareAndCapped() {
        val bill = base.copy(serviceRate = 0.0, vatRate = 0.0, discount = Adjustment(on = true, value = 50.0))
        near(150.0, calc.totals(bill).total)
        near(75.0, calc(bill)[1].total)
        near(0.0, calc.totals(bill.copy(discount = Adjustment(on = true, value = 999.0))).total)
    }

    @Test fun deliveryIsSplitEquallyAndNotTaxed() {
        val bill = base.copy(delivery = Adjustment(on = true, value = 30.0))
        near(280.8, calc.totals(bill).total)
        near(125.4 + 15.0, calc(bill)[0].total)
    }

    @Test fun tipPercentAndFixed() {
        near(250.8 + 20.0, calc.totals(base.copy(tip = Adjustment(on = true, value = 10.0, percent = true))).total)
        near(250.8 + 20.0, calc.totals(base.copy(tip = Adjustment(on = true, value = 20.0))).total)
        near(125.4 + 10.0, calc(base.copy(tip = Adjustment(on = true, value = 20.0)))[0].total)
    }

    @Test fun depositIsSubtractedAndNeverNegative() {
        near(150.8, calc.totals(base.copy(deposit = Adjustment(on = true, value = 100.0))).total)
        near(75.4, calc(base.copy(deposit = Adjustment(on = true, value = 100.0)))[0].total)
        near(0.0, calc.totals(base.copy(deposit = Adjustment(on = true, value = 9999.0))).total)
    }

    @Test fun offAdjustmentsIgnoreTheirValue() {
        val bill = base.copy(delivery = Adjustment(on = false, value = 500.0), deposit = Adjustment(on = false, value = 500.0))
        near(250.8, calc.totals(bill).total)
        assertEquals(calc.totals(base).total, calc.totals(bill).total)
    }
}
