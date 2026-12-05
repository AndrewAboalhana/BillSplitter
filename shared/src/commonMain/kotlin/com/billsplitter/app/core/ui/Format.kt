package com.billsplitter.app.core.ui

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

fun currencyLabel(currency: String): String = currency.ifBlank { "ج.م" }

/** Integer minor units (piasters/cents) -> "12.50". No floating point, so group balances never drift. */
fun Long.formatCents(): String {
    val a = abs(this)
    val s = "${a / 100}.${(a % 100).toString().padStart(2, '0')}"
    return if (this < 0) "-$s" else s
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
        days < -1 -> "عدّى بـ ${-days} أيام"
        days == -1 -> "عدّى بيوم"
        days == 0 -> "النهاردة"
        days == 1 -> "بكره"
        days == 2 -> "بعد يومين"
        days <= 10 -> "بعد $days أيام"
        else -> "بعد $days يوم"
    }
    return "$iso · $rel"
}

/** Weekday of a day number since 1970-01-01: 0 = Sunday ... 6 = Saturday (1970-01-01 was a Thursday). */
fun weekdayOfDay(epochDay: Long): Int = (epochDay + 4).mod(7L).toInt()

/** Next date (strictly after today, UTC) that falls on [dow] (0 = Sunday ... 6 = Saturday), as "yyyy-MM-dd". */
fun nextWeekdayIso(nowMs: Long, dow: Int): String {
    var delta = (dow - weekdayOfDay(nowMs.floorDiv(86_400_000L))).mod(7)
    if (delta == 0) delta = 7
    return isoDatePlusDays(nowMs, delta)
}

/** Next date (strictly after today, UTC) on day-of-month [dom] (1..28), as "yyyy-MM-dd". */
fun nextMonthDayIso(nowMs: Long, dom: Int): String {
    val (y, m, d) = isoDateOf(nowMs).split('-').map { it.toInt() }
    val thisMonth = dom > d
    val ny = if (thisMonth) y else if (m == 12) y + 1 else y
    val nm = if (thisMonth) m else if (m == 12) 1 else m + 1
    return "$ny-${nm.toString().padStart(2, '0')}-${dom.toString().padStart(2, '0')}"
}
