/**
 * Security.ios — Keychain SecureStore and DeviceCheck through Swift bridges (SecurityBridge.swift).
 * Without the Swift handler (old shell) the store falls back to NSUserDefaults so nobody gets signed out.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.security

import com.billsplitter.app.core.platform.KeyValueStore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Implemented in Swift with the Keychain (kSecClassGenericPassword, AfterFirstUnlockThisDeviceOnly). */
interface IosKeychainHandler {
    fun read(key: String): String?
    fun write(key: String, value: String): Boolean
    fun delete(key: String)
}

interface IosDeviceCheckCallback { fun onToken(token: String?) }

/** Implemented in Swift with DCDevice.current.generateToken (base64). */
interface IosDeviceCheckHandler { fun generate(callback: IosDeviceCheckCallback) }

object IosSecurityBridge {
    var keychain: IosKeychainHandler? = null
    var deviceCheck: IosDeviceCheckHandler? = null
}

class IosSecureStore(private val fallback: KeyValueStore) : SecureStore {
    override fun get(key: String): String? = IosSecurityBridge.keychain?.read(key) ?: fallback.getString("secure_$key")
    override fun put(key: String, value: String) {
        val kc = IosSecurityBridge.keychain
        if (kc != null && kc.write(key, value)) fallback.remove("secure_$key") else fallback.putString("secure_$key", value)
    }
    override fun remove(key: String) { IosSecurityBridge.keychain?.delete(key); fallback.remove("secure_$key") }
}

object IosDeviceCheck : AppIntegrity {
    override suspend fun proof(nonce: String): IntegrityProof? {
        val h = IosSecurityBridge.deviceCheck ?: return null
        return suspendCancellableCoroutine { cont ->
            h.generate(object : IosDeviceCheckCallback {
                override fun onToken(token: String?) { if (cont.isActive) cont.resume(token?.takeIf { it.isNotBlank() }?.let { IntegrityProof("ios", it) }) }
            })
        }
    }
}
