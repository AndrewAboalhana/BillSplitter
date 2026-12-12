/**
 * ScanQuotaRepository
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.domain.repository

import com.billsplitter.app.feature.scan.domain.model.ScanQuota
import kotlinx.coroutines.flow.StateFlow

interface ScanQuotaRepository {
    /** null = unknown (signed out, not loaded yet, or offline). */
    val quota: StateFlow<ScanQuota?>
    suspend fun refresh(): Result<Unit>
    fun update(quota: ScanQuota)
    fun clear()
}
