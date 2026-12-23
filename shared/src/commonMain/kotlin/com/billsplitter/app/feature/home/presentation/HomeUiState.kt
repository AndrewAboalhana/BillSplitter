/**
 * HomeUiState — everything the Home screen draws.
 *
 * - [userName]: signed-in display name for the greeting (null = guest → "أهلاً بيك").
 * - [recent]: last 3 bills from local history ("Recent bills" card).
 * - [groups]: groups with my balance ("Your groups" tiles). Empty for guests / no groups.
 * - [owedCents] / [oweCents]: sums over [groups] for the hero tiles; [netCents] = owed - owe (big number).
 * - [offers]: upcoming partner offers ("قريباً مع Split"); empty → section hidden, bell has no dot.
 * Money is integer cents.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.home.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.groups.domain.usecase.GroupOverview
import com.billsplitter.app.feature.history.domain.model.HistoryEntry

import com.billsplitter.app.feature.offers.domain.model.Offer

data class HomeUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val recent: List<HistoryEntry> = emptyList(),
    val userName: String? = null,
    val groups: List<GroupOverview> = emptyList(),
    val offers: List<Offer> = emptyList(),
    /** Offer whose details sheet is open (null = closed). */
    val openOffer: Offer? = null,
    /** Server switch (app_config.flags.offers). */
    val offersEnabled: Boolean = true,
    /** Maintenance / announcement strip from app_config (blank = none). */
    val banner: String = "",
    val bannerWarning: Boolean = false,
    /** «قسمتك» entry cards; the server decides the season and who sees them. */
    val recapCards: List<com.billsplitter.app.feature.recap.domain.model.RecapCard> = emptyList(),
    /** Unread feed rows → coral dot on the bell. */
    val unreadCount: Int = 0,
    /** First load finished (user known, groups + offers fetched or failed). Splash waits on this so Home never jumps. */
    val groupsDone: Boolean = false,
    val offersDone: Boolean = false,
) : BaseUiState {
    val owedCents: Long get() = groups.sumOf { (it.myBalanceCents ?: 0L).coerceAtLeast(0L) }
    val oweCents: Long get() = groups.sumOf { -(it.myBalanceCents ?: 0L).coerceAtMost(0L) }
    val netCents: Long get() = owedCents - oweCents
    /** Show the balance hero only when the user is in at least one group; otherwise the scan hero leads. */
    val hasBalances: Boolean get() = groups.isNotEmpty()
    val ready: Boolean get() = groupsDone && offersDone
}
