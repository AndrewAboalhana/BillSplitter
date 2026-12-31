/**
 * HistoryEntry
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.domain.model

data class HistoryPerson(val name: String, val total: Double, val service: Double = 0.0, val vat: Double = 0.0, val isMe: Boolean = false)

/** One receipt line. [by] = each person's part of [price] before service and VAT, in the order of [HistoryEntry.people]. */
data class HistoryItem(val name: String, val price: Double, val qty: Int, val by: List<Double>)

/** One finished bill split (saved on the device only). */
data class HistoryEntry(
    val id: Long,
    val createdAtMs: Long,
    val currency: String,
    val total: Double,
    val itemCount: Int,
    val people: List<HistoryPerson>,
    /** Shop name from the scan ("" = unknown → the row shows the time instead). */
    val merchant: String = "",
    /** One person on the bill was marked "ده أنا" → "فيها أنا" filter. */
    val includesMe: Boolean = false,
    /** What was on the bill (empty for bills saved before items were kept). Feeds «تحليلك». */
    val items: List<HistoryItem> = emptyList(),
)
