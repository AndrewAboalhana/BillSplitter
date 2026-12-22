/**
 * Security — encrypted storage for secrets (the session tokens) and app-integrity proofs for costly calls.
 *
 * SecureStore: Android Keystore AES-GCM / iOS Keychain. AppIntegrity: Play Integrity (Android) / DeviceCheck (iOS);
 * the server checks it in `scan-receipt` (INTEGRITY_MODE = off | log | enforce).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.security

interface SecureStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
}

/** A platform proof that the request comes from the genuine app on a real device. */
data class IntegrityProof(val platform: String, val token: String)

interface AppIntegrity {
    /** [nonce] binds the proof to this request (Android); null when unavailable — the server decides what to do. */
    suspend fun proof(nonce: String): IntegrityProof?
}

object NoIntegrity : AppIntegrity { override suspend fun proof(nonce: String): IntegrityProof? = null }

/** The nonce the server recomputes: base64url(sha256("scan:<device>:<10-minute bucket>")), no padding. */
object IntegrityNonce {
    fun bucket(epochMs: Long): Long = epochMs / 600_000L
    fun input(deviceId: String, bucket: Long): String = "scan:$deviceId:$bucket"
}
