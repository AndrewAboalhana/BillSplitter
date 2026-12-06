package com.billsplitter.app.feature.receipt.domain.model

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
)

object ReceiptThemes {
    val default = ReceiptTheme("default", "الأساسي", 0xFFFFFFFF, 0xFF1E2B2A, 0xFF2F5D50, emptyList(), "تم الدفع", pro = false)
    val all: List<ReceiptTheme> = listOf(
        default,
        ReceiptTheme("christmas", "كريسماس", 0xFFFFF7F2, 0xFF3A1F1F, 0xFFC0392B, listOf("🎄", "❄️", "🎁"), "كل سنة وانتو طيبين", pro = true),
        ReceiptTheme("ramadan", "رمضان", 0xFF14213D, 0xFFF5E9C8, 0xFFF0C14B, listOf("🌙", "⭐", "🏮"), "رمضان كريم", pro = true),
        ReceiptTheme("eid", "العيد", 0xFFFFF4E0, 0xFF3B2A12, 0xFFE08A1E, listOf("🎉", "🍬", "🎈"), "عيد سعيد", pro = true),
        ReceiptTheme("birthday", "عيد ميلاد", 0xFFFDEFF6, 0xFF3A1A2C, 0xFFD6478F, listOf("🎂", "🎈", "✨"), "هابي بيرثداي", pro = true),
        ReceiptTheme("midnight", "ليلي", 0xFF0F1A17, 0xFFE8F0EB, 0xFF7BC4A4, listOf("🌌", "✨"), "اتقسمت", pro = true),
    )

    fun byId(id: String?): ReceiptTheme = all.firstOrNull { it.id == id } ?: default
}

data class ReceiptLine(val name: String, val amount: String)

/** What the receipt shows. Amounts are pre-formatted strings so the renderer stays dumb. */
data class ReceiptData(
    val lines: List<ReceiptLine> = emptyList(),
    val total: String = "",
    val currency: String = "",
)

/** Figma R6 "styles & motion". Everything beyond [ReceiptStyle.Default] is Pro. */
enum class ReceiptFont(val id: String, val nameAr: String) { Default("default", "الأساسي"), Classic("classic", "كلاسيك"), Ruqaa("ruqaa", "رقعة"), Display("display", "عريض") }
enum class ReceiptBackground(val id: String, val nameAr: String) { None("none", "بدون"), Soft("soft", "هادي"), Bold("bold", "جريء") }
enum class ReceiptPaper(val id: String, val nameAr: String) { Plain("plain", "سادة"), Lined("lined", "سطور"), Grid("grid", "مربعات"), Vintage("vintage", "ورقة قديمة") }
enum class ReceiptStamp(val id: String, val nameAr: String) { Text("text", "نص"), Round("round", "دائري"), Box("box", "مربع"), None("none", "بدون") }
enum class ReceiptMotion(val id: String, val nameAr: String) { None("none", "بدون"), Drop("drop", "نزول الورقة"), Confetti("confetti", "كونفيتي") }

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
) {
    /**
     * Free forever: caption, custom stamp message, plain/lined paper, text/no stamp, default font and background.
     * Pro: other fonts, backgrounds, grid/vintage paper, round/box stamps, motion, hiding the watermark.
     */
    val usesPro: Boolean
        get() = font != ReceiptFont.Default || background != ReceiptBackground.None ||
            paper == ReceiptPaper.Grid || paper == ReceiptPaper.Vintage ||
            stamp == ReceiptStamp.Round || stamp == ReceiptStamp.Box ||
            motion != ReceiptMotion.None || !watermark

    companion object {
        val Default = ReceiptStyle()
        fun isProFont(f: ReceiptFont) = f != ReceiptFont.Default
        fun isProBackground(b: ReceiptBackground) = b != ReceiptBackground.None
        fun isProPaper(p: ReceiptPaper) = p == ReceiptPaper.Grid || p == ReceiptPaper.Vintage
        fun isProStamp(s: ReceiptStamp) = s == ReceiptStamp.Round || s == ReceiptStamp.Box
        fun isProMotion(m: ReceiptMotion) = m != ReceiptMotion.None
    }
}

/** Watermark = the app name. */
const val APP_WATERMARK = "قسّم الحساب · Split"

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
