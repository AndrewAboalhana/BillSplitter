/**
 * ProUseCases
 *
 * Pro use cases: observe/refresh entitlement, load product, purchase + server verification, restore, manage URL.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.domain.usecase

import com.billsplitter.app.core.platform.BillingProduct
import com.billsplitter.app.core.platform.PlatformBilling
import com.billsplitter.app.core.platform.PurchaseOutcome
import com.billsplitter.app.feature.auth.domain.repository.AuthRepository
import com.billsplitter.app.feature.pro.domain.model.ProState
import com.billsplitter.app.feature.pro.domain.model.PurchaseResult
import com.billsplitter.app.feature.pro.domain.repository.ProRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveProStateUseCase(private val repo: ProRepository) {
    operator fun invoke(): StateFlow<ProState> = repo.state
}

class RefreshProUseCase(private val repo: ProRepository) {
    suspend operator fun invoke(): Result<Unit> = repo.refresh()
}

class LoadProProductUseCase(private val billing: PlatformBilling) {
    suspend operator fun invoke(): List<BillingProduct> = runCatching { billing.loadProducts() }.getOrDefault(emptyList())
}

class ManageSubscriptionUrlUseCase(private val billing: PlatformBilling) {
    operator fun invoke(): String = billing.manageSubscriptionUrl()
}

/** Buy through the store, then let the server verify. The server decides; the result here is only for the UI. */
class PurchaseProUseCase(
    private val billing: PlatformBilling,
    private val repo: ProRepository,
    private val auth: AuthRepository,
) {
    suspend operator fun invoke(plan: com.billsplitter.app.core.platform.ProPlan): PurchaseResult {
        val user = auth.user.value ?: return PurchaseResult.Failed("sign_in_required")
        return when (val out = billing.purchase(user.id, plan)) {
            is PurchaseOutcome.Success -> repo.verify(out.token).fold(
                onSuccess = { pro -> if (pro) PurchaseResult.Success else PurchaseResult.Pending },
                onFailure = { PurchaseResult.Failed("verify_failed") },
            )
            PurchaseOutcome.Pending -> PurchaseResult.Pending
            PurchaseOutcome.Cancelled -> PurchaseResult.Cancelled
            // The store may report an error even though the subscription went through (e.g. "already subscribed").
            // Before telling the user it failed, check what the store account owns and let the server verify it.
            is PurchaseOutcome.Error -> {
                val owned = runCatching { billing.ownedTokens() }.getOrDefault(emptyList())
                if (owned.any { t -> repo.verify(t).getOrDefault(false) }) PurchaseResult.Success else PurchaseResult.Failed(out.code)
            }
        }
    }
}

/** "Restore purchases" and "check payment": re-verify every subscription the store account owns. */
class RestorePurchasesUseCase(private val billing: PlatformBilling, private val repo: ProRepository) {
    suspend operator fun invoke(): PurchaseResult {
        val tokens = runCatching { billing.ownedTokens() }.getOrDefault(emptyList())
        var pro = false
        var error: String? = null
        for (t in tokens) repo.verify(t).onSuccess { if (it) pro = true }.onFailure { error = it.message ?: "verify_failed" }
        repo.refresh()
        return when {
            pro || repo.state.value.isPro -> PurchaseResult.Success
            // The store has a subscription but the server refused it: show why (not "nothing found").
            error != null -> PurchaseResult.Failed("verify_failed:$error")
            else -> PurchaseResult.Cancelled
        }
    }
}

/**
 * The Pro answer to gate a paid action on. If the server hasn't answered yet this session, ask it first, so a
 * paying user is never sent to the paywall because of a slow start. Offline → last known (cached) answer.
 */
class EnsureProUseCase(private val repository: ProRepository) {
    suspend operator fun invoke(): Boolean {
        if (!repository.state.value.known) repository.refresh()
        return repository.state.value.isPro
    }
}
