/**
 * InsightsTest — item shares kept with a bill, the parts of a group expense, next payer, forecast, "why it moved", parsers and formatting.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.insights

import com.billsplitter.app.core.ui.groupedCents
import com.billsplitter.app.core.ui.shortDay
import com.billsplitter.app.feature.analysis.data.parseAnalysis
import com.billsplitter.app.feature.analysis.domain.model.Analysis
import com.billsplitter.app.feature.analysis.domain.model.AnalysisPeriod
import com.billsplitter.app.feature.analysis.domain.model.PriceRise
import com.billsplitter.app.feature.analysis.domain.model.SpendTrend
import com.billsplitter.app.feature.analysis.domain.model.TaxSpend
import com.billsplitter.app.feature.analysis.domain.usecase.ExplainSpendingUseCase
import com.billsplitter.app.feature.analysis.domain.usecase.ForecastUseCase
import com.billsplitter.app.feature.bill.domain.model.Adjustment
import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.bill.domain.model.unitKey
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ItemShareUseCase
import com.billsplitter.app.feature.groups.domain.ExpensePartKind
import com.billsplitter.app.feature.groups.domain.usecase.BuildExpensePartsUseCase
import com.billsplitter.app.feature.groups.domain.usecase.BuildItemSplitUseCase
import com.billsplitter.app.feature.groupsummary.data.parseGroupSpending
import com.billsplitter.app.feature.groupsummary.data.parseMemberDetail
import com.billsplitter.app.feature.groupsummary.domain.model.MemberSpending
import com.billsplitter.app.feature.groupsummary.domain.usecase.NextPayerUseCase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InsightsTest {
    private val shares = CalculateSharesUseCase()
    private val people = listOf("a", "b", "c").map { Person(it, "N$it", "", 0, isMe = it == "a") }
    private val bill = Bill(
        items = listOf(BillItem("i0", "Latte", 85.0), BillItem("i1", "Nachos", 100.0, qty = 3), BillItem("i2", "Water", 10.0)),
        people = people,
        assignments = mapOf("i0" to setOf("a"), unitKey("i1", 0) to setOf("a"), unitKey("i1", 1) to setOf("a", "b"), unitKey("i1", 2) to setOf("c"), "i2" to setOf("a", "b", "c")),
        serviceRate = 12.0, vatRate = 14.0,
    )

    @Test fun itemSharesMatchTheSubtotals() {
        val share = ItemShareUseCase()
        shares(bill).forEach { s -> assertEquals(s.subtotal, bill.items.sumOf { share(bill, it, s.person.id) }, 1e-9) }
        assertEquals(50.0, share(bill, bill.items[1], "a"), 1e-9)
    }

    @Test fun expensePartsAddUpToEveryShareToTheCent() {
        val variants = listOf(
            bill,
            bill.copy(discount = Adjustment(true, 7.0, true), delivery = Adjustment(true, 25.0), tip = Adjustment(true, 5.0, true)),
            bill.copy(deposit = Adjustment(true, 60.0)), bill.copy(serviceRate = 0.0, vatRate = 0.0),
        )
        variants.forEach { b ->
            val split = BuildItemSplitUseCase(shares)(b).splits
            val parts = BuildExpensePartsUseCase(shares)(b, split)
            assertEquals(split, parts.groupBy { it.memberId }.mapValues { (_, p) -> p.sumOf { it.amountCents } })
        }
        val a = BuildExpensePartsUseCase(shares)(bill, BuildItemSplitUseCase(shares)(bill).splits).filter { it.memberId == "a" }
        assertEquals(1.5, a.first { it.name == "Nachos" }.units, 0.001); assertEquals(3333L, a.first { it.name == "Nachos" }.unitCents)
        assertEquals(listOf(ExpensePartKind.Item, ExpensePartKind.Item, ExpensePartKind.Item, ExpensePartKind.Service, ExpensePartKind.Vat), a.map { it.kind })
    }

    private fun member(id: String, balance: Long) = MemberSpending(id, id, false, null, 0, 0, balance)

    @Test fun whoeverOwesMostPaysNext() {
        assertEquals("o", NextPayerUseCase()(listOf(member("k", 35000), member("o", -70000), member("s", -100)))?.id)
        assertNull(NextPayerUseCase()(listOf(member("k", 0), member("o", 0))))
    }

    private fun analysis(mine: Long, bills: Int, prev: Long, prevBills: Int, gone: Int = 18) =
        Analysis(AnalysisPeriod.Month, true, "2026-12-01", "2026-12-18", 31, gone, 30, mine, bills, prev, prev, prevBills)

    @Test fun forecastOnlyWithEnoughData() {
        assertEquals(320_000L, ForecastUseCase()(analysis(186_000, 8, 0, 0)))
        assertNull(ForecastUseCase()(analysis(186_000, 4, 0, 0)), "few bills")
        assertNull(ForecastUseCase()(analysis(186_000, 8, 0, 0, gone = 3)), "too early")
        assertNull(ForecastUseCase()(analysis(186_000, 8, 0, 0, gone = 31)), "month over")
    }

    @Test fun reasonNamesTheRealCause() {
        fun trend(mine: Long, n: Int, prev: Long, pn: Int) = ExplainSpendingUseCase()(analysis(mine, n, prev, pn))?.trend
        assertEquals(SpendTrend.MoreTimes, trend(186_000, 8, 141_000, 6))
        assertEquals(SpendTrend.HigherEach, trend(200_000, 6, 141_000, 6))
        assertEquals(SpendTrend.BothUp, trend(260_000, 8, 141_000, 6))
        assertEquals(SpendTrend.FewerTimes, trend(94_000, 4, 141_000, 6))
        assertEquals(SpendTrend.LowerEach, trend(100_000, 6, 141_000, 6))
        assertEquals(SpendTrend.BothDown, trend(60_000, 4, 141_000, 6))
        assertEquals(SpendTrend.HigherEach, trend(300_000, 5, 141_000, 6), "fewer times can't explain more money")
        assertEquals(SpendTrend.Steady, trend(145_000, 6, 141_000, 6))
        assertNull(trend(186_000, 8, 50_000, 2), "not enough to compare with")
    }

    @Test fun numbersOnTheCards() {
        assertEquals(29, PriceRise("Latte", "coffee", "Nile", 8500, "", 11000, "", 3, 7500, emptyList()).percent)
        assertEquals(22, TaxSpend(14_800, 19_300, 157_500).perHundred)
        assertEquals("2,400", 240_000L.groupedCents()); assertEquals("1,850.50", 185_050L.groupedCents()); assertEquals("1,234,567", 123_456_700L.groupedCents())
        assertEquals("1,851", 185_050L.groupedCents(whole = true)); assertEquals("0", 0L.groupedCents()); assertTrue("−1,850" in (-185_000L).groupedCents())
        assertEquals("not a date", shortDay("not a date"))
    }

    private fun json(s: String) = Json.parseToJsonElement(s).jsonObject

    @Test fun parsers() {
        val g = parseGroupSpending(json("""{"name":"Sahel","currency":"EGP","total_cents":740000,"count":3,"members":[{"id":"k","name":"Karim","me":false,"user_id":null,"avatar_ver":0,"paid_cents":240000,"share_cents":185000,"balance_cents":35000},{"id":"u","name":"A","me":true,"user_id":"x","avatar_ver":2,"paid_cents":1,"share_cents":1,"balance_cents":0}]}""")) { u, v -> "$u-$v" }
        assertEquals(listOf(null, "x-2"), g.members.map { it.avatarUrl }); assertEquals(740_000L, g.totalCents); assertTrue(g.members[1].isMe)
        val m = parseMemberDetail(json("""{"paid_cents":240000,"share_cents":185000,"balance_cents":35000,"paid":[{"id":"e","title":"Fuel","date":"2026-12-05","created_at":"x","cents":40000,"total_cents":80000,"k":"transport"}],"share":[{"id":"f","title":"Dinner","date":"2026-12-05","cents":65000,"k":"food","people":4,"items":[{"kind":"item","name":"Shrimp","units":0.500,"cents":43000}]}],"transfers":[{"name":"Omar","cents":-20000}]}"""))
        assertEquals(0.5, m.share.single().parts.single().units); assertEquals(-20_000L, m.transfers.single().cents); assertEquals("transport", m.paid.single().category)
        val a = parseAnalysis(json("""{"period":"year","pro":false,"from":"2026-01-01","today":"2026-12-30","days_total":365,"days_gone":364,"prev_days":365,"mine_cents":5,"bills":1,"prev_cents":0,"prev_same_cents":0,"prev_same_bills":0,"days":[{"i":4,"c":5}],"prev_line":[],"groups":null,"list":[{"title":"","day":"2026-01-04","cents":5,"group":true}],"locked":true}"""))
        assertEquals(AnalysisPeriod.Year, a.period); assertNull(a.groups); assertNull(a.tax); assertTrue(a.locked && a.categories.isEmpty()); assertEquals(4, a.days.single().day)
    }
}
