/**
 * NotificationsUiState — what the Notifications screen draws.
 *
 * - [offers]: upcoming partner offers, listed under "قريباً مع Split".
 * - [isLoading]: first load in progress. Empty + not loading → "مفيش إشعارات جديدة" empty state.
 * Group activity notifications (new expense, settle-up reminders) come later with push (docs/BACKLOG.md).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.offers.domain.model.Offer

data class NotificationsUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    val offers: List<Offer> = emptyList(),
) : BaseUiState
