/**
 * AppleAuthCode — a fresh "Sign in with Apple" authorization code, asked for only while deleting an account so the server
 * can revoke the user's Apple tokens (App Review 5.1.1(v)). iOS only; Android has no Apple sheet.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.auth

interface AppleAuthCode {
    val available: Boolean
    /** Single-use code. Throws [SocialCancelled] when the user closes the sheet. */
    suspend fun request(): String
}

object NoAppleAuthCode : AppleAuthCode {
    override val available = false
    override suspend fun request(): String = error("unavailable")
}
