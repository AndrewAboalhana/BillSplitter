/**
 * ObserveScanQuotaUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.domain.usecase

import com.billsplitter.app.feature.scan.domain.model.ScanQuota
import com.billsplitter.app.feature.scan.domain.repository.ScanQuotaRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveScanQuotaUseCase(private val repository: ScanQuotaRepository) {
    operator fun invoke(): StateFlow<ScanQuota?> = repository.quota
}
