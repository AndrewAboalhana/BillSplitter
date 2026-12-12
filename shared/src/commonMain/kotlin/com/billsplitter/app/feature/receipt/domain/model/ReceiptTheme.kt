/**
 * ReceiptTheme
 *
 * Receipt themes, styles (font, background, paper, stamp, motion) and what is Pro. Built-in catalogue + swatches.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.domain.model

import com.billsplitter.app.core.i18n.tr
/** Data-driven receipt theme (pure Kotlin; colors are ARGB longs). Figma R2/R3/R5. */
data class ReceiptTheme(
    val id: String,
    val nameAr: String,
    val paper: Long,
    val ink: Long,
    val accent: Long,
    val emojis: List<String>,
    val stamp: String,
    /** false = free for everyone; true = Pro only to share. Everyone can preview. */
    val pro: Boolean,
    /** Made by the user in the studio (stored on the device). */
    val custom: Boolean = false,
    val nameEn: String = nameAr,
    val stampEn: String = stamp,
) {
    /** Localised at read time (never cache): custom themes use the user's own text in both languages. */
    val label: String get() = tr(nameAr, nameEn)
    val stampLabel: String get() = tr(stamp, stampEn)
}

object ReceiptThemes {
    val default = ReceiptTheme("default", "الأساسي", 0xFFFFFFFF, 0xFF1E2B2A, 0xFF2F5D50, emptyList(), "تم الدفع", pro = false, nameEn = "Basic", stampEn = "PAID")
    val all: List<ReceiptTheme> = listOf(
        default,
        ReceiptTheme("christmas", "كريسماس", 0xFFFFF7F2, 0xFF3A1F1F, 0xFFC0392B, listOf("🎄", "❄️", "🎁"), "كل سنة وانتو طيبين", pro = true, nameEn = "Christmas", stampEn = "Happy holidays"),
        ReceiptTheme("ramadan", "رمضان", 0xFF14213D, 0xFFF5E9C8, 0xFFF0C14B, listOf("🌙", "⭐", "🏮"), "رمضان كريم", pro = true, nameEn = "Ramadan", stampEn = "Ramadan Kareem"),
        ReceiptTheme("eid", "العيد", 0xFFFFF4E0, 0xFF3B2A12, 0xFFE08A1E, listOf("🎉", "🍬", "🎈"), "عيد سعيد", pro = true, nameEn = "Eid", stampEn = "Eid Mubarak"),
        ReceiptTheme("birthday", "عيد ميلاد", 0xFFFDEFF6, 0xFF3A1A2C, 0xFFD6478F, listOf("🎂", "🎈", "✨"), "هابي بيرثداي", pro = true, nameEn = "Birthday", stampEn = "Happy Birthday"),
        ReceiptTheme("midnight", "ليلي", 0xFF0F1A17, 0xFFE8F0EB, 0xFF7BC4A4, listOf("🌌", "✨"), "اتقسمت", pro = true, nameEn = "Night", stampEn = "SPLIT"),
    )

    fun byId(id: String?): ReceiptTheme = all.firstOrNull { it.id == id } ?: default
}

/** One row: person (or expense) name, amount, and an optional detail line (their items: "برجر · بيتزا"). */
data class ReceiptLine(val name: String, val amount: String, val detail: String = "")

/** What the receipt shows. Amounts are pre-formatted strings so the renderer stays dumb. */
/**
 * What the receipt prints. [title] = shop / group name (canvas "زوبا"), [meta] = small line under it
 * ("٩:٤٠ م · ٤ أشخاص"), [number] = "#0742 · 7 DEC 26" header, [summary] = subtotal / service+VAT / discount rows.
 */
data class ReceiptData(
    val lines: List<ReceiptLine> = emptyList(),
    val total: String = "",
    val currency: String = "",
    val title: String = "",
    val meta: String = "",
    val number: String = "",
    val summary: List<ReceiptLine> = emptyList(),
)

/** Figma R6 "styles & motion". Everything beyond [ReceiptStyle.Default] is Pro. */
enum class ReceiptFont(val id: String, val nameAr: String, val nameEn: String) { Default("default", "الأساسي", "Basic"), Classic("classic", "كلاسيك", "Classic"), Ruqaa("ruqaa", "رقعة", "Naskh"), Display("display", "عريض", "Bold") ; val label: String get() = tr(nameAr, nameEn) }
enum class ReceiptBackground(val id: String, val nameAr: String, val nameEn: String) { None("none", "بدون", "None"), Soft("soft", "هادي", "Calm"), Bold("bold", "جريء", "Bold"), Photo("photo", "صورتك", "Your photo") ; val label: String get() = tr(nameAr, nameEn) }
enum class ReceiptPaper(val id: String, val nameAr: String, val nameEn: String) { Plain("plain", "سادة", "Plain"), Lined("lined", "سطور", "Lined"), Grid("grid", "مربعات", "Grid"), Vintage("vintage", "ورقة قديمة", "Old paper") ; val label: String get() = tr(nameAr, nameEn) }
enum class ReceiptStamp(val id: String, val nameAr: String, val nameEn: String) { Text("text", "نص", "Fade"), Round("round", "دائري", "Round"), Box("box", "مربع", "Square"), None("none", "بدون", "None") ; val label: String get() = tr(nameAr, nameEn) }
enum class ReceiptMotion(val id: String, val nameAr: String, val nameEn: String) { None("none", "بدون", "None"), Drop("drop", "نزول الورقة", "Paper drop"), Confetti("confetti", "كونفيتي", "Confetti"), Lanterns("lanterns", "فوانيس", "Lanterns") ; val label: String get() = tr(nameAr, nameEn) }

data class ReceiptStyle(
    val font: ReceiptFont = ReceiptFont.Default,
    val background: ReceiptBackground = ReceiptBackground.None,
    val paper: ReceiptPaper = ReceiptPaper.Plain,
    val stamp: ReceiptStamp = ReceiptStamp.Text,
    val motion: ReceiptMotion = ReceiptMotion.None,
    /** Pro can hide the app watermark. */
    val watermark: Boolean = true,
    /** Custom stamp message; blank = the theme's own. */
    val stampText: String = "",
    /** Hand-drawn signature (Pro), see [Signature]. Empty = none. */
    val signature: Signature = Signature.Empty,
    /** InstaPay QR + address printed on the receipt (Pro). Address comes from the user's saved InstaPay address. */
    val instapayQr: Boolean = false,
    val instapayAddress: String = "",
    /** Up to [MAX_STICKERS] emoji stickers placed around the paper (Pro). */
    val stickers: List<String> = emptyList(),
    /** Where the receipt sits on the photo stage (pinch / drag / rotate). Only used with [ReceiptBackground.Photo]. */
    val layout: StageLayout = StageLayout(),
) {
    /**
     * Free forever: caption, custom stamp message, plain/lined paper, text/no stamp, default font and background.
     * Pro: other fonts, backgrounds, grid/vintage paper, round/box stamps, motion, hiding the watermark.
     */
    val usesPro: Boolean
        get() = font != ReceiptFont.Default || background != ReceiptBackground.None ||
            paper == ReceiptPaper.Grid || paper == ReceiptPaper.Vintage ||
            stamp == ReceiptStamp.Round || stamp == ReceiptStamp.Box ||
            motion != ReceiptMotion.None || !watermark ||
            signature.isNotEmpty || instapayQr || stickers.isNotEmpty()

    companion object {
        val Default = ReceiptStyle()
        const val MAX_STICKERS = 4
        /** Sticker palette (canvas "ستيكرز"): occasions + food + fun. */
        val STICKERS = listOf("🎉", "🥳", "🎂", "🍕", "🍔", "☕", "🌙", "🏮", "⭐", "❤️", "🔥", "😂", "🙌", "💸", "🧾", "🌴", "🎄", "🐑")
        fun isProFont(f: ReceiptFont) = f != ReceiptFont.Default
        fun isProBackground(b: ReceiptBackground) = b != ReceiptBackground.None
        fun isProPaper(p: ReceiptPaper) = p == ReceiptPaper.Grid || p == ReceiptPaper.Vintage
        fun isProStamp(s: ReceiptStamp) = s == ReceiptStamp.Round || s == ReceiptStamp.Box
        fun isProMotion(m: ReceiptMotion) = m != ReceiptMotion.None
    }
}

/** Watermark = the app name. */
val APP_WATERMARK: String get() = tr("قسّم الحساب · Split", "Bill Splitter · Split")

/** Colors offered in the custom theme editor (ARGB). */
object ThemeSwatches {
    val paper = listOf(0xFFFFFFFF, 0xFFFFF7F2, 0xFFFFF4E0, 0xFFF3EAD7, 0xFFFDEFF6, 0xFFE8F4FF, 0xFFE9F7EC, 0xFF14213D, 0xFF0F1A17, 0xFF1B1B1B)
    val ink = listOf(0xFF1E2B2A, 0xFF3A1F1F, 0xFF3B2A12, 0xFF3A1A2C, 0xFF14213D, 0xFFF5E9C8, 0xFFE8F0EB, 0xFFFFFFFF, 0xFF000000)
    val accent = listOf(0xFF2F5D50, 0xFFC0392B, 0xFFE08A1E, 0xFFD6478F, 0xFF2E6FD8, 0xFF7B3FC4, 0xFF7BC4A4, 0xFFF0C14B, 0xFF00897B)
}

/** "#RRGGBB" → opaque ARGB, or null when not a valid 6-digit hex. */
fun parseHexColor(text: String): Long? {
    val h = text.trim().removePrefix("#")
    if (h.length != 6) return null
    val v = h.toLongOrNull(16) ?: return null
    return 0xFF000000L or v
}

fun colorToHex(argb: Long): String = "#" + (argb and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()

/**
 * A signature as strokes of points normalised to 0..1 (x across, y down) so it scales with the receipt.
 * [encode] packs it as "x,y x,y;x,y …" with two decimals → small enough for the memory `style` JSON (≤ 6 KB).
 */
data class Signature(val strokes: List<List<Pair<Float, Float>>>) {
    val isNotEmpty: Boolean get() = strokes.any { it.size > 1 }
    fun encode(): String = strokes.filter { it.size > 1 }.joinToString(";") { st -> st.joinToString(" ") { (x, y) -> "${q(x)},${q(y)}" } }

    companion object {
        val Empty = Signature(emptyList())
        /** Points kept per signature; extra points are dropped evenly. */
        const val MAX_POINTS = 600
        private fun q(v: Float): String = ((v.coerceIn(0f, 1f) * 100).toInt()).toString()
        fun decode(text: String?): Signature {
            if (text.isNullOrBlank()) return Empty
            return Signature(text.split(';').map { st ->
                st.trim().split(' ').mapNotNull { pt ->
                    val (a, b) = pt.split(',').takeIf { it.size == 2 } ?: return@mapNotNull null
                    val x = a.toIntOrNull() ?: return@mapNotNull null; val y = b.toIntOrNull() ?: return@mapNotNull null
                    x / 100f to y / 100f
                }
            }.filter { it.size > 1 })
        }
        /** Thin a stroke list to at most [MAX_POINTS] points in total. */
        fun of(strokes: List<List<Pair<Float, Float>>>): Signature {
            val total = strokes.sumOf { it.size }
            if (total <= MAX_POINTS) return Signature(strokes)
            val step = (total + MAX_POINTS - 1) / MAX_POINTS
            return Signature(strokes.map { st -> st.filterIndexed { i, _ -> i % step == 0 || i == st.lastIndex } })
        }
    }
}

private val MONTHS = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")

/** Receipt header "#0742 · 7 DEC 26" (Cairo time); the number is derived from the time so it is stable per bill. */
fun receiptNumber(epochMs: Long): String {
    val local = com.billsplitter.app.core.ui.formatDateTime(epochMs + 2 * 3_600_000L) // "2026-12-07 21:40"
    val y = local.substring(2, 4); val mo = local.substring(5, 7).toInt(); val d = local.substring(8, 10).toInt()
    val n = ((epochMs / 60_000) % 10_000).toString().padStart(4, '0')
    return "#$n · $d ${MONTHS[mo - 1]} $y"
}

/** "21:40" Cairo time, for the meta line. */
fun receiptTime(epochMs: Long): String = com.billsplitter.app.core.ui.formatDateTime(epochMs + 2 * 3_600_000L).takeLast(5)

/** Receipt placement on the photo stage: [x] / [y] are fractions of the stage size, [rotation] in degrees. */
data class StageLayout(val scale: Float = 0.6f, val x: Float = 0f, val y: Float = 0f, val rotation: Float = -5f)
