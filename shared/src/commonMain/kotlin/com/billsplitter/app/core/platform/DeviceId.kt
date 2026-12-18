/**
 * DeviceId
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import kotlin.random.Random

/**
 * Hardware-backed id when the platform has one, else a random per-install id, sent with every scan so the daily limit follows the device, not the account.
 * It survives sign-in/out and account changes; a reinstall creates a new one (real attestation: docs/BACKLOG.md).
 */
class DeviceId(private val store: KeyValueStore, private val hardware: HardwareId) {
    val value: String by lazy {
        // Hardware-backed first: clearing app data must not mint a fresh device (and a fresh daily limit).
        hardware.value()?.let { "hw-$it" }?.takeIf { it.length in 16..100 }
            ?: store.getString(KEY)?.takeIf { it.length >= 16 }
            ?: Random.nextBytes(16).joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }.also { store.putString(KEY, it) }
    }

    private companion object { const val KEY = "device_id" }
}
