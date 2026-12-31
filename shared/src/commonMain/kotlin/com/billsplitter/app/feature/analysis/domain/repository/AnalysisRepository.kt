/**
 * AnalysisRepository — the signed-in person's analysis.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.domain.repository

import com.billsplitter.app.feature.analysis.domain.model.Analysis
import com.billsplitter.app.feature.analysis.domain.model.AnalysisPeriod

interface AnalysisRepository {
    suspend fun analysis(period: AnalysisPeriod): Result<Analysis>
}
