/**
 * UpdateUiState — current update requirement + whether the optional prompt was dismissed this session.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.update.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.update.domain.model.UpdateRequirement

data class UpdateUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val requirement: UpdateRequirement = UpdateRequirement.None,
    val optionalDismissed: Boolean = false,
    val checked: Boolean = false,
) : BaseUiState
