/**
 * PlatformBilling
 *
 * expect store billing: load product, purchase (success / pending / cancelled / failed), restore, manage URL.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

/** The Pro subscription as the store sees it (localized price string comes from the store). */
data class BillingProduct(val productId: String, val price: String, val trialDays: Int?)

sealed interface PurchaseOutcome {
    data class Success(val token: String) : PurchaseOutcome
    /** Slow payment methods (carrier billing, cash): the store confirms later; the server learns via RTDN. */
    data object Pending : PurchaseOutcome
    data object Cancelled : PurchaseOutcome
    data class Error(val code: String) : PurchaseOutcome
}

/**
 * Store billing. Android: Google Play Billing. iOS: not implemented yet (StoreKit, see docs/PRO-PLAN.md).
 * The app never decides who is Pro: a purchase token is only handed to the server (verify-purchase).
 */
expect class PlatformBilling {
    suspend fun loadProduct(): BillingProduct?
    /** [accountId] = Supabase user id, sent to the store as the obfuscated account id so the server can bind the purchase. */
    suspend fun purchase(accountId: String): PurchaseOutcome
    /** Tokens of subscriptions this store account currently owns (restore). */
    suspend fun ownedTokens(): List<String>
    fun manageSubscriptionUrl(): String
}

const val PRO_PRODUCT_ID = "pro_monthly"
