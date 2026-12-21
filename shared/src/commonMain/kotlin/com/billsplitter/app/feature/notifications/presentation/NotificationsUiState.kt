/**
 * NotificationsUiState — what the Notifications screen draws.
 *
 * - [items]: the user's feed (new expense, settlement, due soon, reminder), newest first; split into
 *   "النهارده" / "قبل كده" by the screen. Empty for guests.
 * - [offers]: upcoming partner offers under "قريباً مع Split".
 * - [isLoading]: first load. Nothing at all after loading → "مفيش إشعارات جديدة" empty state.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.notifications.domain.model.AppNotification
import com.billsplitter.app.feature.offers.domain.model.Offer

data class NotificationsUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    val items: List<AppNotification> = emptyList(),
    val offers: List<Offer> = emptyList(),
    /** Offer whose details sheet is open (null = closed). */
    val openOffer: Offer? = null,
) : BaseUiState
