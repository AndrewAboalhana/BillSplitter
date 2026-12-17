/**
 * MultiUnitItemsTest — "5× Nachos": whole-line split (closed card) vs per-unit split (open card), unit counts,
 * assignment status, rates applied after the per-unit math, qty edits dropping stale unit keys.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.bill.domain.model.unitKey
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MultiUnitItemsTest {
    private val calc = CalculateSharesUseCase()
    private fun near(a: Double, b: Double) = assertTrue(abs(a - b) < 1e-9, "$a != $b")
    private val people = listOf(Person("a", "Andrew", "", 0), Person("s", "Sara", "", 1), Person("o", "Omar", "", 2), Person("m", "Mariam", "", 3))
    private val nachos = BillItem("i0", "Nachos", 250.0, qty = 5) // 50 each

    @Test
    fun closedCardSplitsWholeLineEqually() {
        val bill = Bill(items = listOf(nachos), people = people, assignments = mapOf("i0" to setOf("a", "s", "o", "m")))
        calc(bill).forEach { near(it.subtotal, 62.5) }
        assertTrue(bill.isAssigned(nachos))
        assertFalse(bill.isPerUnit(nachos))
    }

    @Test
    fun perUnitFourSharedOneAlone() {
        // Units 0..3 shared by all four, unit 4 Mariam alone.
        val a = (0..3).associate { unitKey("i0", it) to setOf("a", "s", "o", "m") } + (unitKey("i0", 4) to setOf("m"))
        val bill = Bill(items = listOf(nachos), people = people, assignments = a)
        val s = calc(bill).associateBy { it.person.id }
        near(s.getValue("a").subtotal, 50.0) // 4 units × 50 / 4
        near(s.getValue("m").subtotal, 100.0) // 50 + 50 alone
        assertEquals(5, s.getValue("m").lines.single().units)
        assertEquals(4, s.getValue("a").lines.single().units)
        near(calc(bill).sumOf { it.subtotal }, 250.0)
        assertTrue(bill.isAssigned(nachos))
    }

    @Test
    fun perUnitIgnoresWholeLineKeyAndFlagsEmptyUnits() {
        val a = mapOf("i0" to setOf("a"), unitKey("i0", 0) to setOf("s"))
        val bill = Bill(items = listOf(nachos), people = people, assignments = a)
        assertTrue(bill.isPerUnit(nachos))
        assertEquals(1, bill.assignedUnits(nachos))
        assertFalse(bill.isAssigned(nachos))
        assertEquals(1, bill.unassigned.size)
        val s = calc(bill).associateBy { it.person.id }
        near(s.getValue("s").subtotal, 50.0)
        near(s.getValue("a").subtotal, 0.0)
    }

    @Test
    fun ratesApplyAfterPerUnitMath() {
        val a = mapOf(unitKey("i0", 0) to setOf("m"), unitKey("i0", 1) to setOf("m"), unitKey("i0", 2) to setOf("a"), unitKey("i0", 3) to setOf("a"), unitKey("i0", 4) to setOf("a"))
        val bill = Bill(items = listOf(nachos), people = people, assignments = a, serviceRate = 12.0, vatRate = 14.0)
        val m = calc(bill).first { it.person.id == "m" }
        near(m.subtotal, 100.0); near(m.service, 12.0); near(m.vat, 15.68); near(m.total, 127.68)
        near(calc(bill).sumOf { it.total }, calc.totals(bill).total)
    }

    @Test
    fun unitPriceAndSingleQty() {
        near(nachos.unitPrice, 50.0)
        val one = BillItem("i1", "Tea", 20.0)
        assertEquals(1, one.qty); near(one.unitPrice, 20.0)
        assertFalse(Bill(items = listOf(one), assignments = mapOf(unitKey("i1", 0) to setOf("a"))).isPerUnit(one))
    }
}
