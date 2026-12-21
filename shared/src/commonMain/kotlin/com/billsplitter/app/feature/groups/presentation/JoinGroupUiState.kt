/**
 * JoinGroupUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.groups.domain.model.InvitePreview

data class JoinGroupUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val signedIn: Boolean = false,
    val code: String = "",
    val preview: InvitePreview? = null,
    val isJoining: Boolean = false,
    val showLimit: Boolean = false,
) : BaseUiState
