/**
 * Format
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import com.billsplitter.app.core.i18n.tr
import kotlin.math.abs
import kotlin.math.roundToLong

/** 2-decimals, no locale surprises (no String.format in common code). */
fun Double.format2(): String {
    val r = (this * 100).roundToLong()
    val a = abs(r)
    val s = "${a / 100}.${(a % 100).toString().padStart(2, '0')}"
    return if (r < 0) "-$s" else s
}

/** For editing fields: 0 -> "", 25.0 -> "25", 25.5 -> "25.5". */
fun Double.toInputText(): String = when {
    this == 0.0 -> ""
    this == this.toLong().toDouble() -> this.toLong().toString()
    else -> this.toString()
}

/** Accepts Arabic-Indic digits and Arabic decimal separators typed on Arabic keyboards. */
fun String.toDoubleOrZero(): Double {
    val normalized = buildString {
        for (c in this@toDoubleOrZero) append(
            when (c) {
                in '٠'..'٩' -> '0' + (c - '٠')
                '٫', ',', '،' -> '.'
                else -> c
            }
        )
    }
    return normalized.trim().toDoubleOrNull() ?: 0.0
}

fun currencyLabel(currency: String): String = currency.ifBlank { tr("ج.م", "EGP") }

/** Integer minor units (piasters/cents) -> "12.50". No floating point, so group balances never drift. */
fun Long.formatCents(): String {
    val a = abs(this)
    val s = "${a / 100}.${(a % 100).toString().padStart(2, '0')}"
    return if (this < 0) "-$s" else s
}

/** Thousands separated: 240000 -> "2,400", 185050 -> "1,850.50". [whole] rounds to full pounds (estimates, analysis). */
fun Long.groupedCents(whole: Boolean = false): String {
    val v = if (whole) (this / 100.0).roundToLong() * 100 else this
    val a = abs(v)
    val s = (a / 100).toString().reversed().chunked(3).joinToString(",").reversed() + if (a % 100 == 0L) "" else ".${(a % 100).toString().padStart(2, '0')}"
    return if (v < 0) "\u2066−$s\u2069" else s
}

/** "2026-12-05" -> "5 ديسمبر" / "5 Dec"; month name alone with [monthOnly]. Returns the input when it isn't a date. */
fun shortDay(iso: String, monthOnly: Boolean = false): String {
    val p = iso.take(10).split('-').mapNotNull { it.toIntOrNull() }
    if (p.size != 3 || p[1] !in 1..12) return iso
    val ar = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")[p[1] - 1]
    val en = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")[p[1] - 1]
    return if (monthOnly) tr(ar, en) else tr("${p[2]} $ar", "${p[2]} ${en.take(3)}")
}

/** "25", "25.5", "٢٥,٥" -> 2500 / 2550 (rounded to the nearest cent). */
fun String.toCentsOrZero(): Long = (toDoubleOrZero() * 100).roundToLong()

/** Epoch millis -> "2026-12-05 02:56" (UTC; pure Kotlin so it works on both platforms). */
fun formatDateTime(epochMs: Long): String {
    val days = epochMs.floorDiv(86_400_000L)
    val secs = epochMs.mod(86_400_000L) / 1000
    // civil-from-days (Howard Hinnant)
    val z = days + 719_468
    val era = z.floorDiv(146_097L)
    val doe = z - era * 146_097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    val y = yoe + era * 400 + if (m <= 2) 1 else 0
    fun two(n: Long) = n.toString().padStart(2, '0')
    return "$y-${two(m)}-${two(d)} ${two(secs / 3600)}:${two(secs % 3600 / 60)}"
}

@OptIn(kotlin.time.ExperimentalTime::class)
fun nowMs(): Long = kotlin.time.Clock.System.now().toEpochMilliseconds()

/** Epoch millis -> "2026-12-05" (UTC). */
fun isoDateOf(epochMs: Long): String = formatDateTime(epochMs).take(10)

fun isoDatePlusDays(fromMs: Long, days: Int): String = isoDateOf(fromMs + days * 86_400_000L)

/** Whole days from today (UTC) to an ISO "yyyy-MM-dd" date: 0 = today, negative = overdue. Null if unparsable. */
fun daysUntil(iso: String, nowMs: Long): Int? {
    val parts = iso.take(10).split('-')
    if (parts.size != 3) return null
    val y0 = parts[0].toLongOrNull() ?: return null
    val m = parts[1].toLongOrNull() ?: return null
    val d = parts[2].toLongOrNull() ?: return null
    // days-from-civil (Howard Hinnant)
    val y = if (m <= 2) y0 - 1 else y0
    val era = y.floorDiv(400L)
    val yoe = y - era * 400
    val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + d - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    val target = era * 146_097 + doe - 719_468
    return (target - nowMs.floorDiv(86_400_000L)).toInt()
}

/** "موعد التسوية" caption: "2026-12-10 · بعد 5 أيام". */
fun dueCaption(iso: String, nowMs: Long): String {
    val days = daysUntil(iso, nowMs) ?: return iso
    val rel = when {
        days < -1 -> tr("عدّى بـ ${-days} أيام", "Overdue by ${-days} days")
        days == -1 -> tr("عدّى بيوم", "Overdue by a day")
        days == 0 -> tr("النهاردة", "Today")
        days == 1 -> tr("بكره", "Tomorrow")
        days == 2 -> tr("بعد يومين", "In 2 days")
        days <= 10 -> tr("بعد $days أيام", "In $days days")
        else -> tr("بعد $days يوم", "In $days day")
    }
    return "$iso · $rel"
}

/**
 * Friendly date for headers and lists, e.g. "الاتنين، ٧ ديسمبر" / "Monday, 7 Dec".
 * Uses Cairo time (UTC+2, Egypt has no DST) so "today" flips at local midnight. Pure Kotlin.
 */
fun friendlyDate(epochMs: Long): String {
    val local = epochMs + 2 * 3_600_000L
    val iso = formatDateTime(local) // yyyy-MM-dd HH:mm
    val month = iso.substring(5, 7).toInt()
    val day = iso.substring(8, 10).toInt()
    val weekday = ((local.floorDiv(86_400_000L) + 4).mod(7L)).toInt() // 1970-01-01 was a Thursday (index 4, Sunday = 0)
    val arDays = listOf("الأحد", "الاتنين", "التلات", "الأربع", "الخميس", "الجمعة", "السبت")
    val enDays = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    val arMonths = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    val enMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    return tr("${arDays[weekday]}، $day ${arMonths[month - 1]}", "${enDays[weekday]}, $day ${enMonths[month - 1]}")
}

/** "النهارده" / "امبارح" / "3 ديسمبر" in Cairo time — the day caption on history rows. */
fun dayLabel(epochMs: Long, nowMs: Long): String {
    val day = (epochMs + 2 * 3_600_000L).floorDiv(86_400_000L)
    val today = (nowMs + 2 * 3_600_000L).floorDiv(86_400_000L)
    if (day == today) return tr("النهارده", "Today")
    if (day == today - 1) return tr("امبارح", "Yesterday")
    return friendlyDate(epochMs).substringAfter(tr("، ", ", "))
}

/** True when both instants fall in the same calendar month, Cairo time. */
fun sameMonth(aMs: Long, bMs: Long): Boolean = formatDateTime(aMs + 2 * 3_600_000L).take(7) == formatDateTime(bMs + 2 * 3_600_000L).take(7)

/** Morning/evening greeting by Cairo hour. */
fun greeting(epochMs: Long): String {
    val hour = ((epochMs + 2 * 3_600_000L).mod(86_400_000L) / 3_600_000L).toInt()
    return if (hour in 5..11) tr("صباح الخير", "Good morning") else tr("مساء الخير", "Good evening")
}
