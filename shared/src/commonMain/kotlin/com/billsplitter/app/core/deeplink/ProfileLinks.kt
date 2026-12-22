/**
 * ProfileLinks
 *
 * Personal profile links: shared as an https page (u.html?u=name) that opens billsplitter://u/name.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.deeplink

object ProfileLinks {
    const val BASE = "https://andrewaboalhana.github.io/BillSplitter/u.html"
    private val USERNAME = Regex("^[a-z0-9_]{3,20}$")

    fun webLink(username: String): String = "$BASE?u=${username.lowercase()}"

    /** Short form shown on cards. */
    fun display(username: String): String = "split · @${username.lowercase()}"

    fun isValidUsername(raw: String): Boolean = USERNAME.matches(raw.trim().lowercase())

    /** billsplitter://u/NAME, <BASE>?u=NAME or .../u/NAME → "name"; null for anything else. */
    fun parse(url: String): String? {
        val u = url.trim()
        val fromScheme = Regex("^${InviteLinks.SCHEME}://u/([A-Za-z0-9_]+)", RegexOption.IGNORE_CASE).find(u)?.groupValues?.get(1)
        val https = u.startsWith("https://", ignoreCase = true)
        val fromQuery = if (https && u.contains("u.html")) Regex("[?&]u=([A-Za-z0-9_]+)").find(u)?.groupValues?.get(1) else null
        val fromPath = if (https) Regex("/u/([A-Za-z0-9_]+)").find(u)?.groupValues?.get(1) else null
        return (fromScheme ?: fromQuery ?: fromPath)?.lowercase()?.takeIf { USERNAME.matches(it) }
    }
}
