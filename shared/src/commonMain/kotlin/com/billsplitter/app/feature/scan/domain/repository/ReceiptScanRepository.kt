/**
 * ReceiptScanRepository
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.domain.repository

import com.billsplitter.app.feature.scan.domain.model.ScanResult

interface ReceiptScanRepository {
    /** [jpeg] is an already-compressed JPEG. Sent to the backend, which owns the AI key and the daily limit. */
    suspend fun scan(jpeg: ByteArray): Result<ScanResult>
}
