/**
 * PushTokenSource — where the device push token comes from.
 *
 * - Android: FCM, implemented in :androidApp (FcmTokenSource) and handed to Koin at startup.
 * - iOS: not wired yet ([NoPushTokenSource]) — see docs/IOS-PENDING.md (needs the Apple account + APNs key).
 * [platform] is stored next to the token ("android" / "ios") so the sender knows how to address it.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.push

interface PushTokenSource {
    val platform: String
    /** Current token, or null when push isn't available on this device/build. */
    suspend fun token(): String?
}

/** Default when the platform has no push yet (iOS today, tests). */
object NoPushTokenSource : PushTokenSource {
    override val platform: String = "none"
    override suspend fun token(): String? = null
}
