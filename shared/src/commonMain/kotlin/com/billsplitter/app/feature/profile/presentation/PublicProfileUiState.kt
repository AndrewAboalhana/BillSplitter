/**
 * PublicProfileUiState — someone's profile opened from a link / QR.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.groups.domain.model.GroupSummary
import com.billsplitter.app.feature.profile.domain.model.PublicProfile

data class PublicProfileUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    val username: String = "",
    val profile: PublicProfile? = null,
    val notFound: Boolean = false,
    val showMenu: Boolean = false,
    val showReport: Boolean = false,
    val showBlockConfirm: Boolean = false,
    /** Non-null = "ضيفه لجروب" picker is open. */
    val groupChoices: List<GroupSummary>? = null,
    val isBusy: Boolean = false,
) : BaseUiState
