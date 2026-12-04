package com.billsplitter.app.feature.scan.data.source

/** Returns the raw text the model produced (should contain a JSON object). */
interface ReceiptScanDataSource {
    suspend fun extract(jpegBase64: String, apiKey: String, model: String): String
}
