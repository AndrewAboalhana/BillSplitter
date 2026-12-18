/**
 * InviteLinks
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.deeplink

import com.billsplitter.app.core.i18n.tr
/**
 * Invite links. Shared as an https page (clickable in WhatsApp) that opens the app via the custom scheme
 * or shows the code to type. Once a custom domain exists, switch BASE and add App Links / Universal Links.
 */
object InviteLinks {
    const val SCHEME = "billsplitter"
    const val BASE = "https://andrewaboalhana.github.io/BillSplitter/join.html"

    fun webLink(code: String): String = "$BASE?c=${normalize(code)}"

    fun shareText(groupName: String, code: String): String =
        tr("ادخل جروب \"$groupName\" على قسّم الحساب 🧾\nالكود: ${display(code)}\n${webLink(code)}", "Join the group \"$groupName\" on Bill Splitter 🧾\nCode: ${display(code)}\n${webLink(code)}")

    /** Upper-case, letters+digits only ("k7m2-9qxp4a" -> "K7M29QXP4A"). */
    fun normalize(raw: String): String = raw.filter { it.isLetterOrDigit() }.uppercase()

    /** "K7M29QXP4A" -> "K7M2-9QXP4A" for reading aloud / typing. */
    fun display(code: String): String = normalize(code).let { if (it.length > 4) it.take(4) + "-" + it.drop(4) else it }

    /** Extracts a code from billsplitter://join/CODE, <BASE>?c=CODE or .../join/CODE; null for anything else. */
    fun parse(url: String): String? {
        val u = url.trim()
        val fromScheme = Regex("^$SCHEME://join/([A-Za-z0-9-]+)", RegexOption.IGNORE_CASE).find(u)?.groupValues?.get(1)
        val fromQuery = if (u.startsWith("https://", ignoreCase = true)) Regex("[?&]c=([A-Za-z0-9-]+)").find(u)?.groupValues?.get(1) else null
        val fromPath = if (u.startsWith("https://", ignoreCase = true)) Regex("/join/([A-Za-z0-9-]+)").find(u)?.groupValues?.get(1) else null
        val code = normalize(fromScheme ?: fromQuery ?: fromPath ?: return null)
        return code.takeIf { it.length == CODE_LENGTH }
    }

    const val CODE_LENGTH = 10
}
