/**
 * ReceiptMemory
 *
 * A saved receipt: theme, style, data snapshot, caption, date; `locked` when Pro lapsed.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.domain.model

/** A saved themed receipt (Pro). When [locked] the server withholds the content: shown blurred until Pro is back. */
data class ReceiptMemory(
    val id: String,
    val title: String?,
    val theme: ReceiptTheme?,
    val style: ReceiptStyle?,
    val data: ReceiptData?,
    val caption: String,
    /** ISO timestamp from the server. */
    val createdAt: String,
    val locked: Boolean,
) {
    val year: String get() = createdAt.take(4)
}
