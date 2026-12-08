/**
 * HistoryEntry
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.domain.model

data class HistoryPerson(val name: String, val total: Double)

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
    /** The signed-in user was one of the people on the bill (name match) → "فيها أنا" filter. */
    val includesMe: Boolean = false,
)
