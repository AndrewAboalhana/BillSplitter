package com.billsplitter.app.core.platform

import kotlin.random.Random

/**
 * Random per-install id sent with every scan so the daily limit follows the device, not the account.
 * It survives sign-in/out and account changes; a reinstall creates a new one (real attestation: docs/BACKLOG.md).
 */
class DeviceId(private val store: KeyValueStore) {
    val value: String by lazy {
        store.getString(KEY)?.takeIf { it.length >= 16 }
            ?: Random.nextBytes(16).joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }.also { store.putString(KEY, it) }
    }

    private companion object { const val KEY = "device_id" }
}
