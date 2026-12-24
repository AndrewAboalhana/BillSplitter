/**
 * SettleUiState — the "Settle up" screen for all groups.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settle.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.settle.domain.model.SettleLine

/** One group card. */
data class SettleCard(val groupId: String, val name: String, val icon: String, val currency: String, val myBalanceCents: Long, val lines: List<SettleLine>)

data class SettleUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    /** Groups with something open. */
    val cards: List<SettleCard> = emptyList(),
    /** Names of groups where I'm square. */
    val settledNames: List<String> = emptyList(),
    val owedCents: Long = 0L,
    val oweCents: Long = 0L,
    /** "Did you pay?" sheet. */
    val paying: SettleLine? = null,
    /** "Got it" confirmation (only when the payer hadn't told us). */
    val receiving: SettleLine? = null,
    /** My waiting claim: ask again / take it back. */
    val waiting: SettleLine? = null,
    /** Line key whose request is running: its buttons are off. */
    val busyKey: String? = null,
) : BaseUiState
