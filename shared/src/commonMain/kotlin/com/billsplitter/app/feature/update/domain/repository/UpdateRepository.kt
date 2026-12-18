/**
 * UpdateRepository — reads the public app_config row for a platform.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.update.domain.repository

import com.billsplitter.app.feature.update.domain.model.AppConfig

interface UpdateRepository {
    suspend fun config(platform: String): Result<AppConfig?>
    /** Last config fetched this session (null until the first check / when it failed). */
    val current: kotlinx.coroutines.flow.StateFlow<AppConfig?>
}
