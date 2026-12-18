/**
 * ScanReceiptUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.domain.usecase

import com.billsplitter.app.core.platform.compressToJpeg
import com.billsplitter.app.feature.scan.domain.model.ScanResult
import com.billsplitter.app.feature.scan.domain.repository.ReceiptScanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ScanReceiptUseCase(private val repository: ReceiptScanRepository) {
    suspend operator fun invoke(rawImage: ByteArray): Result<ScanResult> {
        val jpeg = withContext(Dispatchers.Default) { runCatching { compressToJpeg(rawImage) } }
            .getOrElse { return Result.failure(it) }
        return repository.scan(jpeg)
    }
}
