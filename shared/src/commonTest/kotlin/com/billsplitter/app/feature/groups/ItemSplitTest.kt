/**
 * ItemSplitTest
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups

import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.groups.domain.SplitPerson
import com.billsplitter.app.feature.groups.domain.usecase.BuildItemSplitUseCase
import com.billsplitter.app.feature.groups.domain.usecase.MembersToBillPeopleUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ItemSplitTest {
    private val people = MembersToBillPeopleUseCase()(listOf(SplitPerson("m1", "أحمد"), SplitPerson("m2", "سارة"), SplitPerson("m3", "كريم")))
    private val build = BuildItemSplitUseCase(CalculateSharesUseCase())

    @Test
    fun memberIdsBecomePersonIds() {
        assertEquals(listOf("m1", "m2", "m3"), people.map { it.id })
    }

    @Test
    fun eachMemberPaysOnlyForTheirItemsAndTotalsAddUp() {
        val bill = Bill(
            items = listOf(BillItem("i0", "بيتزا", 100.0), BillItem("i1", "عصير", 20.0), BillItem("i2", "سلطة", 30.0)),
            people = people,
            // m3 has nothing; pizza is shared by m1+m2; juice only m1; salad only m2
            assignments = mapOf("i0" to setOf("m1", "m2"), "i1" to setOf("m1"), "i2" to setOf("m2")),
        )
        val r = build(bill)
        assertEquals(7000L, r.splits["m1"]) // 50 + 20
        assertEquals(8000L, r.splits["m2"]) // 50 + 30
        assertFalse("m3" in r.splits, "a member with no items gets no split row")
        assertEquals(15000L, r.totalCents)
        assertEquals(r.totalCents, r.splits.values.sum())
    }

    @Test
    fun serviceAndVatAreIncludedPerMember() {
        val bill = Bill(
            items = listOf(BillItem("i0", "برجر", 100.0)),
            people = people, assignments = mapOf("i0" to setOf("m1")), serviceRate = 10.0, vatRate = 10.0,
        )
        val r = build(bill)
        // 100 + 10 service = 110; vat 10% of 110 = 11 -> 121
        assertEquals(12100L, r.splits["m1"])
        assertEquals(12100L, r.totalCents)
    }
}
