/**
 * AssignUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.assign.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.bill.domain.model.Bill

data class AssignUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val bill: Bill = Bill(),
    val activePersonId: String? = null,
    /** Each person's total incl. service/VAT (group item split "كل واحد عليه"). */
    val shares: Map<String, Double> = emptyMap(),
) : BaseUiState
