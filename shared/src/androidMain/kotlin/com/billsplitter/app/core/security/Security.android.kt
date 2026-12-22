/**
 * Security.android — Keystore-backed SecureStore (AES-256-GCM, key never leaves the Keystore) and Play Integrity.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityTokenRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.coroutines.resume

class AndroidSecureStore(context: Context) : SecureStore {
    private val prefs = context.getSharedPreferences("split_secure", Context.MODE_PRIVATE)

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    override fun get(key: String): String? = runCatching {
        val stored = prefs.getString(key, null) ?: return null
        val (iv, ct) = stored.split(':').map { Base64.decode(it, Base64.NO_WRAP) }
        val c = Cipher.getInstance(TRANSFORM).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv)) }
        String(c.doFinal(ct), Charsets.UTF_8)
    }.getOrNull() // key lost (e.g. restored to a new device) → treated as signed out

    override fun put(key: String, value: String) {
        val c = Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val ct = c.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(key, Base64.encodeToString(c.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP)).apply()
    }

    override fun remove(key: String) { prefs.edit().remove(key).apply() }

    private companion object {
        const val ALIAS = "split_secure_v1"
        const val TRANSFORM = "AES/GCM/NoPadding"
    }
}

/** Play Integrity (classic request). [cloudProjectNumber] = 0 → disabled. */
class PlayIntegrity(private val context: Context, private val cloudProjectNumber: Long) : AppIntegrity {
    override suspend fun proof(nonce: String): IntegrityProof? {
        if (cloudProjectNumber <= 0L) return null
        return suspendCancellableCoroutine { cont ->
            runCatching {
                IntegrityManagerFactory.create(context)
                    .requestIntegrityToken(IntegrityTokenRequest.builder().setNonce(nonce).setCloudProjectNumber(cloudProjectNumber).build())
                    .addOnSuccessListener { if (cont.isActive) cont.resume(IntegrityProof("android", it.token())) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }.onFailure { if (cont.isActive) cont.resume(null) }
        }
    }
}
