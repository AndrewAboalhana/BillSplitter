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
    val products: List<BillingProduct> = emptyList(),
    val selectedPlan: com.billsplitter.app.core.platform.ProPlan = com.billsplitter.app.core.platform.ProPlan.Yearly,
    val productLoaded: Boolean = false,
    val purchasing: Boolean = false,
    val pending: Boolean = false,
    /** Paywall subtitle from the dashboard (app_config values pro_subtitle_ar / _en); null = built-in copy. */
    val subtitle: String? = null,
) : BaseUiState {
    val product: BillingProduct? get() = products.firstOrNull { it.plan == selectedPlan } ?: products.firstOrNull()
    fun plan(p: com.billsplitter.app.core.platform.ProPlan): BillingProduct? = products.firstOrNull { it.plan == p }
    /** Yearly vs 12× monthly, rounded down; null when either plan is missing or currencies differ. */
    val yearlySavingPercent: Int? get() {
        val m = plan(com.billsplitter.app.core.platform.ProPlan.Monthly) ?: return null
        val y = plan(com.billsplitter.app.core.platform.ProPlan.Yearly) ?: return null
        if (m.currency != y.currency || m.priceMicros <= 0) return null
        val pct = (100 - y.priceMicros * 100 / (m.priceMicros * 12)).toInt()
        return pct.takeIf { it > 0 }
    }
}
