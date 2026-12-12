/**
 * PlatformBilling
 *
 * expect store billing: load product, purchase (success / pending / cancelled / failed), restore, manage URL.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

/** Pro billing periods = Play base plans of [PRO_PRODUCT_ID] (ids "monthly" / "yearly"). */
enum class ProPlan(val basePlanId: String) { Monthly("monthly"), Yearly("yearly") }

/**
 * One Pro plan as the store sees it. [price] is the store's localized string; [priceMicros] + [currency] let the UI
 * compute "save N%" between plans. [trialDays] = free-trial offer on that plan, if any.
 */
data class BillingProduct(val plan: ProPlan, val price: String, val priceMicros: Long, val currency: String, val trialDays: Int?)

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
    /** Available plans (empty = store unavailable / product not set up). */
    suspend fun loadProducts(): List<BillingProduct>
    /** [accountId] = Supabase user id, sent to the store as the obfuscated account id so the server can bind the purchase. */
    suspend fun purchase(accountId: String, plan: ProPlan): PurchaseOutcome
    /** Tokens of subscriptions this store account currently owns (restore). */
    suspend fun ownedTokens(): List<String>
    fun manageSubscriptionUrl(): String
}

/** One Play subscription with two base plans (monthly, yearly). Must match Play Console + docs/PRO-SETUP.md. */
const val PRO_PRODUCT_ID = "split_pro"
