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
