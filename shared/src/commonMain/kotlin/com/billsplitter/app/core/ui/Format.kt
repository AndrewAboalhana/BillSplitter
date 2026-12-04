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
