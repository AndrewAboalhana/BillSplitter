package com.billsplitter.app.feature.scan.domain.model

data class ScannedItem(val name: String, val price: Double)

data class ScanResult(
    val items: List<ScannedItem>,
    val currency: String?,
    val serviceRate: Double?,
    val vatRate: Double?,
)

/** User-facing (Arabic) message, shown as-is in the error card. */
class ScanException(message: String) : Exception(message)
