/**
 * IosHomeEntry — what the Swift shell calls for «بيتنا»: buttons on notifications, widget links, widget refresh.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.deeplink.PendingGroupOpen
import com.billsplitter.app.feature.household.IosDoneCallback
import com.billsplitter.app.feature.household.IosHomeWidgets
import com.billsplitter.app.feature.household.domain.HomeSession
import com.billsplitter.app.feature.household.domain.HomeStart
import com.billsplitter.app.feature.household.domain.HomeWidgets
import com.billsplitter.app.feature.household.domain.usecase.HandleHomeActionUseCase
import com.billsplitter.app.feature.household.domain.usecase.HomeAction
import com.billsplitter.app.feature.household.domain.usecase.HomeActionTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.koin.mp.KoinPlatform
import platform.Foundation.NSURLComponents
import platform.Foundation.NSURLQueryItem

/** [error] = what to tell the person; null = done. */
interface IosActionCallback { fun onResult(error: String?) }

/** The server's button groups ("claim,decline" → category "claim_decline"). A group missing here arrives without buttons. */
fun homeActionGroups(): List<String> = listOf("claim,decline", "claim_bill,open", "open", "add", "add_due,have_due", "swap_yes,swap_no")
fun homeActionLabel(key: String): String = HomeAction.entries.firstOrNull { it.key == key }?.label().orEmpty()
fun homeActionOpensApp(key: String): Boolean = HomeAction.entries.firstOrNull { it.key == key }?.opensApp != false

fun handleHomeAction(key: String, groupId: String?, itemId: String?, billId: String?, cycle: String?, keys: String?, callback: IosActionCallback) {
    val action = HomeAction.entries.firstOrNull { it.key == key } ?: return callback.onResult(null)
    fun String?.orNull() = this?.takeIf { it.isNotEmpty() }
    val list = keys.orNull()?.let { runCatching { (Json.parseToJsonElement(it) as JsonArray).mapNotNull { k -> (k as? JsonPrimitive)?.contentOrNull } }.getOrNull() }.orEmpty()
    CoroutineScope(Dispatchers.Main).launch {
        // iOS allows about 30 seconds in the background.
        val r = withTimeoutOrNull(20_000) { KoinPlatform.getKoin().get<HandleHomeActionUseCase>()(action, HomeActionTarget(groupId.orNull(), itemId.orNull(), billId.orNull(), cycle.orNull()?.toIntOrNull(), list)) }
        callback.onResult(if (r?.isSuccess == true) null else (r?.exceptionOrNull() ?: BackendException("network")).toUserMessage())
        KoinPlatform.getKoin().getOrNull<HomeWidgets>()?.sync()
    }
}

/** billsplitter://home?group=…&tab=shop|bills&start=write|list|pay&bill=… (a press on a widget). */
internal fun handleHomeLink(url: String): Boolean {
    val c = NSURLComponents(string = url); if (c.host != "home") return false
    val q = c.queryItems.orEmpty().mapNotNull { it as? NSURLQueryItem }.associate { it.name to it.value }
    val koin = KoinPlatform.getKoin(); val group = q["group"] ?: return true
    koin.get<HomeSession>().start.value = when (q["start"]) { "write" -> HomeStart.Write; "list" -> HomeStart.List; "pay" -> q["bill"]?.let { HomeStart.Pay(it) }; else -> null }
    koin.get<PendingGroupOpen>().offerTap(group, if (q["tab"] == "bills") PendingGroupOpen.HOME_BILLS else PendingGroupOpen.HOME_SHOP)
    return true
}

fun refreshHomeWidgets(done: IosDoneCallback) {
    val widgets = KoinPlatform.getKoin().getOrNull<HomeWidgets>() as? IosHomeWidgets ?: return done.onDone()
    CoroutineScope(Dispatchers.Main).launch { try { widgets.refresh() } finally { done.onDone() } }
}
