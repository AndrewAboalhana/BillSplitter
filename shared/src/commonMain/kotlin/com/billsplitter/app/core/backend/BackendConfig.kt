/**
 * BackendConfig
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.backend

/** Supabase project URL + anon (public) key. Injected per platform at startup; see supabase/README.md. */
class BackendConfig(val url: String, val anonKey: String) {
    val isConfigured: Boolean get() = url.startsWith("http") && anonKey.isNotBlank()
}
