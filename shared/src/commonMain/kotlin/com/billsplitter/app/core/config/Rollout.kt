/**
 * Rollout — the same FNV-1a 32-bit bucket the server uses (public.fnv1a32 / rollout_bucket), so a flag at 20 %
 * is on for exactly the same users in the app and in the API.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.config

object Rollout {
    fun fnv1a32(text: String): Long {
        var h = 2166136261L
        for (b in text.encodeToByteArray()) {
            h = (h xor (b.toLong() and 0xFF)) and 0xFFFFFFFFL
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        return h
    }

    /** 0..99 for [flag] + [userId]. */
    fun bucket(flag: String, userId: String): Int = (fnv1a32("$flag:$userId") % 100).toInt()
}
