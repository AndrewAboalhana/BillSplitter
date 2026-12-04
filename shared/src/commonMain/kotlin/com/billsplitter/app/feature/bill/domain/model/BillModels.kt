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

data class Bill(
    val items: List<BillItem> = emptyList(),
    val people: List<Person> = emptyList(),
    /** itemId -> personIds sharing it */
    val assignments: Map<String, Set<String>> = emptyMap(),
    val serviceRate: Double = 0.0,
    val vatRate: Double = 0.0,
    val currency: String = "",
    /** User chose to type items instead of scanning; shows the items step even when the list is empty. */
    val manualEntry: Boolean = false,
) {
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
)

data class BillTotals(
    val net: Double,
    val service: Double,
    val vat: Double,
    val total: Double,
)
