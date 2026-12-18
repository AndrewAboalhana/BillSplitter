/**
 * ProState
 *
 * Entitlement as the server sees it: isPro, store status, expiry. Billing result types live here too.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.domain.model

/** Mirror of the server entitlement (my_entitlement()). The server is the only authority on who is Pro. */
data class ProState(
    val isPro: Boolean = false,
    val status: String? = null,
    /** ISO timestamp from the server, e.g. 2027-01-06T10:00:00+00:00. */
    val expiresAt: String? = null,
    /**
     * True once the server answered for this account in this session. Before that [isPro] may come from the
     * on-device cache (last known answer) — screens must not send a user to the paywall while this is false.
     */
    val known: Boolean = false,
) {
    val expiresDate: String? get() = expiresAt?.take(10)
}

sealed interface PurchaseResult {
    data object Success : PurchaseResult
    data object Pending : PurchaseResult
    data object Cancelled : PurchaseResult
    data class Failed(val code: String) : PurchaseResult
}
