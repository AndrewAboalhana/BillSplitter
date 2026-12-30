/**
 * GroupScanSession
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain

import kotlinx.coroutines.flow.MutableStateFlow

/** A group member as the item splitter needs it. */
data class SplitPerson(val id: String, val name: String, val isMe: Boolean = false, val avatarUrl: String? = null)

/** Result of splitting a receipt by items: [splits] are cents per member id and add up to [totalCents]. */
data class ItemSplit(val totalCents: Long, val splits: Map<String, Long>)

enum class ExpensePartKind(val key: String) { Item("item"), Service("service"), Vat("vat"), Other("other") }

/** One line of what a member's share is made of. [units] 0.5 = half of one unit. Per member the lines add up to the share. */
data class ExpensePart(val memberId: String, val kind: ExpensePartKind, val name: String, val units: Double, val unitCents: Long, val amountCents: Long)

/** In-memory hand-off between the group "new expense" form and the receipt scanner / item assignment. */
class GroupScanSession {
    /** True while the scanner was opened from a group expense (so "next" returns to the form). */
    val active = MutableStateFlow(false)
    /** Scanned total (service + VAT included) as input text, consumed once by the form. */
    val scannedAmount = MutableStateFlow<String?>(null)
    /** True when the user wants each item assigned to specific members instead of one total. */
    val splitByItems = MutableStateFlow(false)
    /** The group's members, handed to the item assignment screen as the people of the bill. */
    val members = MutableStateFlow<List<SplitPerson>>(emptyList())
    /** Per-member amounts from the item assignment, consumed once by the form. */
    val itemSplit = MutableStateFlow<ItemSplit?>(null)
    /** Set by the group screen's "صوّر فاتورة": the expense form opens straight into the scanner once. */
    val scanOnOpen = MutableStateFlow(false)
}
