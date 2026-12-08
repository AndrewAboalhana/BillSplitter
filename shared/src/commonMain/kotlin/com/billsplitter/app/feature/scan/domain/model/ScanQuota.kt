/**
 * ScanQuota
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.domain.model

/** Receipt scans used today (server-enforced, resets at Cairo midnight). */
data class ScanQuota(val used: Int, val limit: Int) {
    val remaining: Int get() = (limit - used).coerceAtLeast(0)
    val exhausted: Boolean get() = remaining == 0
}
