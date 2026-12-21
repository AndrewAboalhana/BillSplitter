/**
 * OffersRepository — source of upcoming partner offers (Supabase `offers` table, read-only via RLS).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.offers.domain.repository

import com.billsplitter.app.feature.offers.domain.model.Offer

interface OffersRepository {
    /** Active offers ordered by start date; empty list when none (the UI then hides the section). */
    suspend fun upcomingOffers(): Result<List<Offer>>

    /** Counts one tap on an offer (aggregate number only, nothing about the user). */
    suspend fun trackClick(id: String): Result<Unit> = Result.success(Unit)
}
