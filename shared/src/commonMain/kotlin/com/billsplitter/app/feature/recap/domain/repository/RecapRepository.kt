/**
 * RecapRepository
 *
 * Recap RPCs (own data only).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.domain.repository

import com.billsplitter.app.feature.recap.domain.model.Recap
import com.billsplitter.app.feature.recap.domain.model.RecapCard
import com.billsplitter.app.feature.recap.domain.model.RecapPeriod

interface RecapRepository {
    suspend fun recap(period: RecapPeriod): Result<Recap>
    /** What Home should show right now (the server decides the season). */
    suspend fun cards(): Result<List<RecapCard>>
}
