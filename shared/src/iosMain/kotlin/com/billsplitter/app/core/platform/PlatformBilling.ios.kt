/**
 * PlatformBilling.ios
 *
 * iOS actual: StoreKit not wired yet (returns no product) — see docs/IOS-PENDING.md.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

/** StoreKit is not implemented yet (docs/PRO-PLAN.md step 6). Pro can still be active on iOS if bought on Android. */
actual class PlatformBilling {
    actual suspend fun loadProducts(): List<BillingProduct> = emptyList()
    actual suspend fun purchase(accountId: String, plan: ProPlan): PurchaseOutcome = PurchaseOutcome.Error("unsupported")
    actual suspend fun ownedTokens(): List<String> = emptyList()
    actual fun manageSubscriptionUrl(): String = "https://apps.apple.com/account/subscriptions"
}
