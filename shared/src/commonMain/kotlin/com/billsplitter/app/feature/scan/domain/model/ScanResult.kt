/**
 * ScanResult
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.domain.model

/** [price] = line total; [qty] = printed quantity (1 when not printed). */
data class ScannedItem(val name: String, val price: Double, val qty: Int = 1)

data class ScanResult(
    val items: List<ScannedItem>,
    val currency: String?,
    val serviceRate: Double?,
    val vatRate: Double?,
    val delivery: Double? = null,
    val discount: Double? = null,
    val discountPercent: Boolean = false,
    val tip: Double? = null,
    val tipPercent: Boolean = false,
    val deposit: Double? = null,
    /** Shop / restaurant name from the receipt header (null = not printed). */
    val merchant: String? = null,
) {
    fun toDetected() = com.billsplitter.app.feature.bill.domain.model.DetectedAdjustments(
        currency, serviceRate, vatRate, delivery, discount, discountPercent, tip, tipPercent, deposit, merchant,
    )
}

/** User-facing (Arabic) message, shown as-is in the error card. */
class ScanException(message: String) : Exception(message)
