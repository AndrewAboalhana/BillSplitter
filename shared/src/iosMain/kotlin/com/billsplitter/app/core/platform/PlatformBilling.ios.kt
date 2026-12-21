/**
 * PlatformBilling.ios
 *
 * iOS actual: StoreKit 2 through [IosBillingBridge], which the Swift shell (StoreKitBridge.swift) fills at launch.
 * - Products: auto-renewable subscriptions "split_pro_monthly" / "split_pro_yearly" (group "Split Pro").
 * - Purchase sets appAccountToken = Supabase user id; success hands "apple:<transactionId>" to verify-purchase,
 *   where the server asks Apple for the real status. The app never decides who is Pro.
 * - Until the shell registers the bridge (or on an old build), it behaves like "store unavailable".
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.coroutines.resume

/** Swift → Kotlin result: [status] = "ok" | "success" | "pending" | "cancelled" | "error"; [value] = JSON, transaction id or error code. */
interface IosResultCallback { fun onResult(status: String, value: String) }

/** Implemented in Swift (StoreKitBridge.swift). Protocols bridge more predictably than Kotlin lambdas. */
interface IosBillingHandler {
    /** onResult("ok", json array of {plan, price, micros, currency, trialDays?}) */
    fun loadProducts(callback: IosResultCallback)
    /** planId "monthly"/"yearly"; accountId = Supabase user id → appAccountToken. onResult(status, transactionId or error code) */
    fun purchase(planId: String, accountId: String, callback: IosResultCallback)
    /** onResult("ok", json array of transaction ids this App Store account currently owns) */
    fun owned(callback: IosResultCallback)
}

/** Set from Swift at launch: IosBillingBridge.shared.handler = StoreKitBridge() */
object IosBillingBridge { var handler: IosBillingHandler? = null }

private fun callback(block: (String, String) -> Unit) = object : IosResultCallback {
    override fun onResult(status: String, value: String) = block(status, value)
}

actual class PlatformBilling {
    private val json = Json { ignoreUnknownKeys = true }

    actual suspend fun loadProducts(): List<BillingProduct> {
        val handler = IosBillingBridge.handler ?: return emptyList()
        val text = suspendCancellableCoroutine<String> { cont -> handler.loadProducts(callback { _, v -> if (cont.isActive) cont.resume(v) }) }
        return runCatching {
            (json.parseToJsonElement(text) as JsonArray).mapNotNull { e ->
                val o = e as? JsonObject ?: return@mapNotNull null
                val plan = ProPlan.entries.firstOrNull { it.basePlanId == o["plan"]?.jsonPrimitive?.contentOrNull } ?: return@mapNotNull null
                BillingProduct(
                    plan = plan,
                    price = o["price"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    priceMicros = o["micros"]?.jsonPrimitive?.longOrNull ?: 0L,
                    currency = o["currency"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    trialDays = o["trialDays"]?.jsonPrimitive?.intOrNull,
                )
            }
        }.getOrDefault(emptyList())
    }

    actual suspend fun purchase(accountId: String, plan: ProPlan): PurchaseOutcome {
        val handler = IosBillingBridge.handler ?: return PurchaseOutcome.Error("unsupported")
        val (status, value) = suspendCancellableCoroutine<Pair<String, String>> { cont ->
            handler.purchase(plan.basePlanId, accountId, callback { s, v -> if (cont.isActive) cont.resume(s to v) })
        }
        return when (status) {
            "success" -> PurchaseOutcome.Success("apple:$value")
            "pending" -> PurchaseOutcome.Pending
            "cancelled" -> PurchaseOutcome.Cancelled
            else -> PurchaseOutcome.Error(value.ifBlank { "failed" })
        }
    }

    actual suspend fun ownedTokens(): List<String> {
        val handler = IosBillingBridge.handler ?: return emptyList()
        val text = suspendCancellableCoroutine<String> { cont -> handler.owned(callback { _, v -> if (cont.isActive) cont.resume(v) }) }
        return runCatching {
            (json.parseToJsonElement(text) as JsonArray).mapNotNull { it.jsonPrimitive.contentOrNull?.let { id -> "apple:$id" } }
        }.getOrDefault(emptyList())
    }

    actual fun manageSubscriptionUrl(): String = "https://apps.apple.com/account/subscriptions"
}
