/**
 * RecapUseCases
 *
 * Load one recap / the Home entry cards.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.domain.usecase

import com.billsplitter.app.feature.recap.domain.model.Recap
import com.billsplitter.app.feature.recap.domain.model.RecapCard
import com.billsplitter.app.feature.recap.domain.model.RecapPeriod
import com.billsplitter.app.feature.recap.domain.repository.RecapRepository

class GetRecapUseCase(private val repo: RecapRepository) {
    suspend operator fun invoke(period: RecapPeriod): Result<Recap> = repo.recap(period)
}

class GetRecapCardsUseCase(private val repo: RecapRepository) {
    suspend operator fun invoke(): Result<List<RecapCard>> = repo.cards()
}
