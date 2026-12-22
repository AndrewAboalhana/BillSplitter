/**
 * BackendConfig
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.backend

/**
 * Supabase project URL + anon (public) key. Injected per platform at startup; see supabase/README.md.
 * [googleWebClientId] = Google OAuth *Web* client id (public) used by native Google sign-in; blank hides the button.
 */
class BackendConfig(
    val url: String, val anonKey: String, val googleWebClientId: String = "",
    /** Google Cloud project number for Play Integrity (public); 0 = off. */
    val playCloudProject: Long = 0L,
) {
    val isConfigured: Boolean get() = url.startsWith("http") && anonKey.isNotBlank()
}
