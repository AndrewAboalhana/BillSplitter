package com.billsplitter.app.core.platform

/** StoreKit is not implemented yet (docs/PRO-PLAN.md step 6). Pro can still be active on iOS if bought on Android. */
actual class PlatformBilling {
    actual suspend fun loadProduct(): BillingProduct? = null
    actual suspend fun purchase(accountId: String): PurchaseOutcome = PurchaseOutcome.Error("unsupported")
    actual suspend fun ownedTokens(): List<String> = emptyList()
    actual fun manageSubscriptionUrl(): String = "https://apps.apple.com/account/subscriptions"
}
