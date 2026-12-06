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
enum class ReceiptFont(val id: String, val nameAr: String) { Default("default", "الأساسي"), Serif("serif", "كلاسيك"), Mono("mono", "ريسيت") }
enum class ReceiptBackground(val id: String, val nameAr: String) { None("none", "بدون"), Soft("soft", "هادي"), Bold("bold", "جريء") }
enum class ReceiptPaper(val id: String, val nameAr: String) { Plain("plain", "سادة"), Lined("lined", "سطور"), Grid("grid", "مربعات") }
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
) {
    /** True when anything differs from the free defaults. */
    val isCustom: Boolean get() = this != Default

    companion object { val Default = ReceiptStyle() }
}
