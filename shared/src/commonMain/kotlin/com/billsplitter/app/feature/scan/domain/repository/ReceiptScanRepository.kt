package com.billsplitter.app.feature.scan.domain.repository

import com.billsplitter.app.feature.scan.domain.model.ScanResult

interface ReceiptScanRepository {
    /** [jpeg] is an already-compressed JPEG. Provider/key/model come from saved settings. */
    suspend fun scan(jpeg: ByteArray): Result<ScanResult>
}
