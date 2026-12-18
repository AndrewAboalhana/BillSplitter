/**
 * CalculateSharesUseCaseTest
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CalculateSharesUseCaseTest {
    private val calc = CalculateSharesUseCase()
    private fun near(a: Double, b: Double) = assertTrue(abs(a - b) < 1e-9, "$a != $b")

    private val ahmed = Person("p0", "أحمد", "😊", 0)
    private val sara = Person("p1", "سارة", "😎", 1)

    @Test
    fun sharedItemSplitsEvenlyAndRatesApplyPerPerson() {
        val bill = Bill(
            items = listOf(BillItem("i0", "بيتزا", 100.0), BillItem("i1", "عصير", 20.0)),
            people = listOf(ahmed, sara),
            assignments = mapOf("i0" to setOf("p0", "p1"), "i1" to setOf("p0")),
            serviceRate = 12.0,
            vatRate = 14.0,
        )
        val shares = calc(bill)
        // ahmed: sub = 50 + 20 = 70; svc = 8.4; vat = (78.4)*0.14 = 10.976; total = 89.376
        near(shares[0].subtotal, 70.0)
        near(shares[0].service, 8.4)
        near(shares[0].vat, 10.976)
        near(shares[0].total, 89.376)
        // sara: sub = 50; svc = 6; vat = 56*0.14 = 7.84; total = 63.84
        near(shares[1].total, 63.84)
    }

    @Test
    fun totalsMatchSumOfAssignedWhenEverythingAssigned() {
        val bill = Bill(
            items = listOf(BillItem("i0", "a", 30.0), BillItem("i1", "b", 70.0)),
            people = listOf(ahmed, sara),
            assignments = mapOf("i0" to setOf("p0"), "i1" to setOf("p0", "p1")),
            serviceRate = 10.0,
        )
        val sum = calc(bill).sumOf { it.total }
        near(sum, calc.totals(bill).total)
    }

    @Test
    fun unassignedItemsAreExcludedFromPeopleButCounted() {
        val bill = Bill(items = listOf(BillItem("i0", "a", 10.0)), people = listOf(ahmed))
        assertEquals(0.0, calc(bill)[0].total)
        assertEquals(1, bill.unassigned.size)
    }
}
