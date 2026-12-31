/**
 * Quantity — how much of an item: weights in quarters and eighths, litres, eggs, pieces, or "20 pounds' worth".
 * Unit keys are the ones the server stores (shop_items.unit).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.model

import com.billsplitter.app.core.i18n.tr
import kotlin.math.floor
import kotlin.math.round

enum class QtyUnit(val key: String) {
    Kg("kg"), Litre("l"), Egg("egg"), Piece("pc"), Pack("pk"), Bunch("bn"), Loaf("lf"), Money("egp");
    companion object { fun of(key: String): QtyUnit = entries.firstOrNull { it.key == key } ?: Piece }
}

data class Quantity(val amount: Double, val unit: QtyUnit)

/** How an item is usually bought: its unit, the amount one tap adds, and the amounts offered on buttons. [Measure.code] is the "u" of home_catalog.json. */
enum class Measure(val code: String, val unit: QtyUnit, val default: Double, val stops: List<Double>, val quick: List<Double>) {
    Weight("W", QtyUnit.Kg, 1.0, listOf(.25, .5, .75, 1.0, 1.5, 2.0, 3.0, 5.0), listOf(.5, 1.0, 2.0, 3.0)),
    SmallWeight("G", QtyUnit.Kg, .25, listOf(.125, .25, .5, .75, 1.0, 1.5, 2.0), listOf(.125, .25, .5, 1.0)),
    Litres("L", QtyUnit.Litre, 1.0, listOf(.5, 1.0, 1.5, 2.0, 3.0, 5.0), listOf(.5, 1.0, 2.0, 3.0)),
    Eggs("E", QtyUnit.Egg, 15.0, listOf(6.0, 10.0, 15.0, 30.0, 60.0), listOf(6.0, 10.0, 15.0, 30.0)),
    Pieces("P", QtyUnit.Piece, 1.0, listOf(1.0, 2.0, 3.0, 4.0, 6.0, 12.0), listOf(1.0, 2.0, 3.0, 4.0)),
    Packs("K", QtyUnit.Pack, 1.0, listOf(1.0, 2.0, 3.0, 4.0, 5.0), listOf(1.0, 2.0, 3.0, 4.0)),
    Bunches("B", QtyUnit.Bunch, 1.0, listOf(1.0, 2.0, 3.0, 4.0), listOf(1.0, 2.0, 3.0, 4.0)),
    Loaves("N", QtyUnit.Loaf, 10.0, listOf(5.0, 10.0, 15.0, 20.0), listOf(5.0, 10.0, 15.0, 20.0)),
    TopUp("M", QtyUnit.Money, 100.0, listOf(50.0, 100.0, 200.0, 300.0), listOf(50.0, 100.0, 200.0, 300.0));

    val defaultQuantity: Quantity get() = Quantity(default, unit)

    /** "By weight / by piece / by price" choices for this item; one entry = nothing to choose. */
    val units: List<QtyUnit> get() = when (this) { TopUp -> listOf(unit); Weight -> listOf(unit, QtyUnit.Piece, QtyUnit.Money); else -> listOf(unit, QtyUnit.Money) }

    fun stopsFor(u: QtyUnit): List<Double> = when {
        u == unit -> stops
        u == QtyUnit.Money -> listOf(10.0, 20.0, 50.0, 100.0, 200.0)
        u == QtyUnit.Kg -> Weight.stops
        u == QtyUnit.Litre -> Litres.stops
        else -> Pieces.stops
    }
    fun quickFor(u: QtyUnit): List<Double> = if (u == unit) quick else stopsFor(u).take(4)
    fun startOf(u: QtyUnit): Quantity = if (u == unit) defaultQuantity else Quantity(if (u == QtyUnit.Money) 50.0 else 1.0, u)

    companion object { fun of(code: String): Measure = entries.firstOrNull { it.code == code } ?: Pieces }
}

private const val EPS = 1e-6

/** Next / previous amount: along the item's own stops, then by the last gap ("2, 3, 5, 7..."). Never below the smallest stop. */
fun Quantity.step(measure: Measure, up: Boolean): Quantity {
    val s = measure.stopsFor(unit); val gap = s.last() - s[s.size - 2]
    return copy(
        amount = if (up) s.firstOrNull { it > amount + EPS } ?: (amount + gap)
        else if (amount > s.last() + EPS) maxOf(s.last(), amount - gap)
        else s.lastOrNull { it < amount - EPS } ?: s.first(),
    )
}

/** "1.5", "250", "1000" with no trailing zeros (KMP-pure). */
internal fun Double.plain(): String {
    val v = round(this * 1000) / 1000; val whole = floor(v)
    return if (v == whole) whole.toLong().toString() else v.toString()
}

private fun fraction(f: Double): Pair<String, String>? = when (f) {
    .125 -> "تُمن" to "⅛"; .25 -> "ربع" to "¼"; .5 -> "نص" to "½"; .75 -> "تلات تربع" to "¾"; else -> null
}

/** "ربع كيلو" / "¼ kg", "كيلو ونص" / "1½ kg", "كرتونة" / "1 tray". [short] drops the unit where the tile already says enough. */
fun Quantity.label(short: Boolean = false): String {
    val whole = floor(amount + EPS); val part = round((amount - whole) * 1000) / 1000; val n = amount.plain(); val w = whole.toLong()
    return when (unit) {
        QtyUnit.Kg, QtyUnit.Litre -> {
            val ar = if (unit == QtyUnit.Kg) "كيلو" else "لتر"; val en = if (unit == QtyUnit.Kg) "kg" else "L"
            val f = fraction(part)
            when {
                part != 0.0 && f == null -> tr("$n $ar", "$n $en")
                w == 0L && f != null -> tr(if (short) f.first else "${f.first} $ar", if (short) f.second else "${f.second} $en")
                else -> tr((if (w > 1) "$w " else "") + ar + (f?.let { " و${it.first}" } ?: ""), "$w${f?.second ?: ""} $en")
            }
        }
        QtyUnit.Money -> tr("بـ $n ج.م", "EGP $n")
        QtyUnit.Egg -> when (w) {
            30L -> tr("كرتونة", "1 tray"); 60L -> tr("كرتونتين", "2 trays")
            else -> if (short) n else tr("$n ${if (w <= 10) "بيضات" else "بيضة"}", "$n eggs")
        }
        QtyUnit.Loaf -> if (short) n else tr("$n ${if (w <= 10) "أرغفة" else "رغيف"}", "$n loaves")
        QtyUnit.Pack -> tr(counted(w, n, "كيس", "كيسين", "أكياس"), if (w == 1L) "1 pack" else "$n packs")
        QtyUnit.Bunch -> tr(counted(w, n, "حزمة", "حزمتين", "حزم"), if (w == 1L) "1 bunch" else "$n bunches")
        QtyUnit.Piece -> if (w == 1L && part == 0.0) tr("واحدة", "1") else n
    }
}

private fun counted(w: Long, n: String, one: String, two: String, many: String) = when { w == 1L -> one; w == 2L -> two; w <= 10 -> "$n $many"; else -> "$n $one" }
