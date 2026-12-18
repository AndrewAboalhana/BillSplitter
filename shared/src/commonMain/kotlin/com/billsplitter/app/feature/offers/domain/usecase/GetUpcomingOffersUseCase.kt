/**
 * GetUpcomingOffersUseCase — loads the "قريباً مع Split" offers for Home and Notifications.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.offers.domain.usecase

import com.billsplitter.app.feature.offers.domain.model.Offer
import com.billsplitter.app.feature.offers.domain.repository.OffersRepository

class GetUpcomingOffersUseCase(private val repository: OffersRepository) {
    suspend operator fun invoke(): Result<List<Offer>> = repository.upcomingOffers()
}
