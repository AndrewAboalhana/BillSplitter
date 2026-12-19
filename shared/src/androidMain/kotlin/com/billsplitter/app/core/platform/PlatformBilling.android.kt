/**
 * PlatformBilling.android
 *
 * Android actual: Google Play Billing 8 — product `split_pro` with base plans "monthly" / "yearly" (each may carry a free-trial offer),
 * purchase flow (switching plans happens in the Play subscription center), query purchases.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

actual class PlatformBilling(private val context: Context) {
    private var waiting: CompletableDeferred<PurchaseOutcome>? = null
    private var cachedDetails: ProductDetails? = null

    private val listener = PurchasesUpdatedListener { result, purchases ->
        val outcome = when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val p = purchases.orEmpty().firstOrNull { PRO_PRODUCT_ID in it.products }
                when {
                    p == null -> PurchaseOutcome.Error("no_purchase")
                    p.purchaseState == Purchase.PurchaseState.PURCHASED -> PurchaseOutcome.Success(p.purchaseToken)
                    p.purchaseState == Purchase.PurchaseState.PENDING -> PurchaseOutcome.Pending
                    else -> PurchaseOutcome.Error("bad_state")
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> PurchaseOutcome.Cancelled
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> PurchaseOutcome.Error("already_owned")
            else -> PurchaseOutcome.Error("billing_${result.responseCode}")
        }
        waiting?.complete(outcome)
    }

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(listener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    private suspend fun ensureConnected(): Boolean {
        if (client.isReady) return true
        return suspendCancellableCoroutine { cont ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (cont.isActive) cont.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                }
                override fun onBillingServiceDisconnected() { /* auto reconnection is enabled */ }
            })
        }
    }

    private suspend fun details(): ProductDetails? {
        cachedDetails?.let { return it }
        if (!ensureConnected()) return null
        val params = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRO_PRODUCT_ID).setProductType(BillingClient.ProductType.SUBS).build(),
            ),
        ).build()
        val found: List<ProductDetails> = suspendCancellableCoroutine { cont ->
            client.queryProductDetailsAsync(params) { result, queryResult ->
                if (cont.isActive) {
                    cont.resume(if (result.responseCode == BillingClient.BillingResponseCode.OK) queryResult.productDetailsList else emptyList())
                }
            }
        }
        return found.firstOrNull().also { cachedDetails = it }
    }

    /** Offers of one base plan; prefer the one that starts with a free trial, else the base plan itself. */
    private fun ProductDetails.bestOffer(plan: ProPlan): ProductDetails.SubscriptionOfferDetails? =
        subscriptionOfferDetails?.filter { it.basePlanId == plan.basePlanId }?.let { offers ->
            offers.firstOrNull { o -> o.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L } } ?: offers.firstOrNull { it.offerId == null } ?: offers.firstOrNull()
        }

    actual suspend fun loadProducts(): List<BillingProduct> {
        val d = details() ?: return emptyList()
        return ProPlan.entries.mapNotNull { plan ->
            val offer = d.bestOffer(plan) ?: return@mapNotNull null
            val phases = offer.pricingPhases.pricingPhaseList
            val paid = phases.lastOrNull { it.priceAmountMicros > 0L } ?: return@mapNotNull null
            val trial = phases.firstOrNull { it.priceAmountMicros == 0L }
            BillingProduct(plan, paid.formattedPrice, paid.priceAmountMicros, paid.priceCurrencyCode, trial?.billingPeriod?.let(::isoPeriodToDays))
        }
    }

    actual suspend fun purchase(accountId: String, plan: ProPlan): PurchaseOutcome {
        val activity = CurrentActivity.get() ?: return PurchaseOutcome.Error("no_activity")
        val d = details() ?: return PurchaseOutcome.Error("product_unavailable")
        val offer = d.bestOffer(plan) ?: return PurchaseOutcome.Error("product_unavailable")
        val flow = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).setOfferToken(offer.offerToken).build()),
            )
            .setObfuscatedAccountId(accountId)
            .build()
        val deferred = CompletableDeferred<PurchaseOutcome>()
        waiting = deferred
        val started = client.launchBillingFlow(activity, flow)
        if (started.responseCode != BillingClient.BillingResponseCode.OK) {
            waiting = null
            return PurchaseOutcome.Error("billing_${started.responseCode}")
        }
        return try { deferred.await() } finally { waiting = null }
    }

    actual suspend fun ownedTokens(): List<String> {
        if (!ensureConnected()) return emptyList()
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        return suspendCancellableCoroutine { cont ->
            client.queryPurchasesAsync(params) { result, purchases ->
                if (cont.isActive) {
                    cont.resume(
                        if (result.responseCode == BillingClient.BillingResponseCode.OK)
                            purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }.map { it.purchaseToken }
                        else emptyList(),
                    )
                }
            }
        }
    }

    actual fun manageSubscriptionUrl(): String =
        "https://play.google.com/store/account/subscriptions?sku=$PRO_PRODUCT_ID&package=${context.packageName}"

    /** "P7D" -> 7, "P1W" -> 7, "P1M" -> 30. Only used for the "N days free" label. */
    private fun isoPeriodToDays(p: String): Int? {
        val m = Regex("P(?:(\\d+)W)?(?:(\\d+)D)?").matchEntire(p)
        if (m != null && (m.groupValues[1].isNotEmpty() || m.groupValues[2].isNotEmpty())) {
            return (m.groupValues[1].toIntOrNull() ?: 0) * 7 + (m.groupValues[2].toIntOrNull() ?: 0)
        }
        return if (p == "P1M") 30 else null
    }
}
