/**
 * RefreshScanQuotaUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.domain.usecase

import com.billsplitter.app.feature.scan.domain.repository.ScanQuotaRepository

class RefreshScanQuotaUseCase(private val repository: ScanQuotaRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.refresh()
    fun clear() = repository.clear()
}
