/**
 * TrackOfferClickUseCase — counts a tap on an offer card so partners can see how often their offer was opened.
 * Fire-and-forget: failures are ignored by callers.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.offers.domain.usecase

import com.billsplitter.app.feature.offers.domain.repository.OffersRepository

class TrackOfferClickUseCase(private val repository: OffersRepository) {
    suspend operator fun invoke(id: String): Result<Unit> = repository.trackClick(id)
}
