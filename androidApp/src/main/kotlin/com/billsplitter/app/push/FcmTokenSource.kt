/**
 * FcmTokenSource — Android [PushTokenSource] backed by Firebase Cloud Messaging.
 * Wraps the Task-based `FirebaseMessaging.token` in a coroutine (no play-services coroutine dependency).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.push

import com.billsplitter.app.core.push.PushTokenSource
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class FcmTokenSource : PushTokenSource {
    override val platform: String = "android"

    override suspend fun token(): String? = suspendCancellableCoroutine { cont ->
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            cont.resume(if (task.isSuccessful) task.result else null)
        }
    }
}
