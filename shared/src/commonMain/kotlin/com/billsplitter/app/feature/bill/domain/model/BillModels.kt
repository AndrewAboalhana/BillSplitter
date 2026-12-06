package com.billsplitter.app.feature.bill.domain.model

data class Person(
    val id: String,
    val name: String,
    val emoji: String,
    val colorIndex: Int,
)

data class BillItem(
    val id: String,
    val name: String,
    val price: Double,
)

enum class AdjustmentKind { Tax, Service, Discount, Delivery, Tip, Deposit }

/** An optional bill adjustment: [percent] = true means [value] is a % of the subtotal, otherwise a fixed amount. */
data class Adjustment(val on: Boolean = false, val value: Double = 0.0, val percent: Boolean = false)

data class Bill(
    val items: List<BillItem> = emptyList(),
    val people: List<Person> = emptyList(),
    /** itemId -> personIds sharing it */
    val assignments: Map<String, Set<String>> = emptyMap(),
    val serviceRate: Double = 0.0,
    val vatRate: Double = 0.0,
    val currency: String = "",
    val serviceOn: Boolean = true,
    val vatOn: Boolean = true,
    /** Applied to the items before service and VAT. */
    val discount: Adjustment = Adjustment(percent = true),
    /** Fixed amount, split equally between the people. */
    val delivery: Adjustment = Adjustment(),
    val tip: Adjustment = Adjustment(percent = true),
    /** Already paid in advance; deducted from the total, split by each person's share. */
    val deposit: Adjustment = Adjustment(),
    /** User chose to type items instead of scanning; shows the items step even when the list is empty. */
    val manualEntry: Boolean = false,
) {
    val effectiveServiceRate: Double get() = if (serviceOn) serviceRate else 0.0
    val effectiveVatRate: Double get() = if (vatOn) vatRate else 0.0
    val assignedCount: Int get() = items.count { assignments[it.id].orEmpty().isNotEmpty() }
    val unassigned: List<BillItem> get() = items.filter { assignments[it.id].orEmpty().isEmpty() }
}

data class ShareLine(val name: String, val share: Double, val splitCount: Int)

data class PersonShare(
    val person: Person,
    val lines: List<ShareLine>,
    val subtotal: Double,
    val service: Double,
    val vat: Double,
    val total: Double,
    val discount: Double = 0.0,
    val delivery: Double = 0.0,
    val tip: Double = 0.0,
    val deposit: Double = 0.0,
)

data class BillTotals(
    val net: Double,
    val service: Double,
    val vat: Double,
    val total: Double,
    val discount: Double = 0.0,
    val delivery: Double = 0.0,
    val tip: Double = 0.0,
    val deposit: Double = 0.0,
)
