/**
 * GroupsUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.groups.domain.model.GroupSummary

data class GroupsUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val signedIn: Boolean = false,
    val groups: List<GroupSummary> = emptyList(),
    /** My balance per group id in cents (+ owed to me, − I owe, null = unknown) for the row chips. */
    val balances: Map<String, Long?> = emptyMap(),
    val loaded: Boolean = false,
    val showCreate: Boolean = false,
    val newName: String = "",
    /** Picked icon key on "جروب جديد" (default sparkle). */
    val newIcon: String = "sparkle",
    val isCreating: Boolean = false,
    val createError: String? = null,
    val isPro: Boolean = false,
    val showLimit: Boolean = false,
) : BaseUiState
