/**
 * ProUiState
 *
 * Pro screen state: account, entitlement (ProState), store product, purchase/pending flags.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.core.platform.BillingProduct
import com.billsplitter.app.feature.pro.domain.model.ProState

data class ProUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val signedIn: Boolean = false,
    val pro: ProState = ProState(),
    val product: BillingProduct? = null,
    val productLoaded: Boolean = false,
    val purchasing: Boolean = false,
    val pending: Boolean = false,
) : BaseUiState
