/**
 * RolloutTest — the app's bucket must equal the server's (supabase/tests/rpc_test_remote_config.sql).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core

import com.billsplitter.app.core.config.Rollout
import com.billsplitter.app.feature.update.domain.model.AppConfig
import com.billsplitter.app.feature.update.domain.model.FlagRollout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RolloutTest {
    private val u = "00000000-0000-0000-0000-000000000001"
    private fun cfg(vararg r: Pair<String, FlagRollout>, flags: Map<String, Boolean> = emptyMap(), maintenance: Boolean = false) =
        AppConfig(1, 1, "", "", "", flags = flags, rollouts = r.toMap(), maintenance = maintenance)

    @Test fun sameVectorsAsSql() {
        assertEquals(3144425824L, Rollout.fnv1a32("profiles:$u"))
        assertEquals(2243693477L, Rollout.fnv1a32("scan:عربي"))
        assertEquals(24, Rollout.bucket("profiles", u))
    }

    @Test fun rules() {
        assertTrue(cfg().isOn("profiles", u, 5))
        assertFalse(cfg("profiles" to FlagRollout(percent = 20)).isOn("profiles", u, 5))
        assertTrue(cfg("profiles" to FlagRollout(percent = 30)).isOn("profiles", u, 5))
        assertTrue(cfg("profiles" to FlagRollout(percent = 0, users = setOf(u))).isOn("profiles", u, 5))
        assertFalse(cfg("profiles" to FlagRollout(minVersion = 6)).isOn("profiles", u, 5))
        assertFalse(cfg(flags = mapOf("profiles" to false)).isOn("profiles", u, 5))
        assertFalse(cfg(maintenance = true).isOn("scan", u, 5))
        assertFalse(cfg("profiles" to FlagRollout(percent = 50)).isOn("profiles", null, 5))
    }
}
