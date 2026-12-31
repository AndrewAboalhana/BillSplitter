/**
 * ParseShoppingTextUseCase — "نص كيلو جبنة رومي وربع لانشون وطماطم بعشرين جنيه" → items with amounts. On the phone, free, no network.
 *
 * A clause ends at a comma, a new line, an Arabic "و" that starts another item, or the next amount ("طماطم كيلو خيار نص كيلو"). The rest of the words become the note ("ناشفة").
 * What it can't place comes back with [ParsedItem.key] = null, so the caller can ask the AI once or add it as the home's own item.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.usecase

import com.billsplitter.app.feature.household.domain.model.CatalogItem
import com.billsplitter.app.feature.household.domain.model.Measure
import com.billsplitter.app.feature.household.domain.model.QtyUnit
import com.billsplitter.app.feature.household.domain.model.Quantity
import com.billsplitter.app.feature.household.domain.model.ShopPlace

data class ParsedItem(val key: String?, /** The words as written; the name of a new item. */ val text: String, val quantity: Quantity, val note: String = "", val urgent: Boolean = false,
    /** Where a new item is bought, when the AI said. */ val place: ShopPlace? = null,
    /** Set once the AI placed it: the words as written, to teach the home (blank = nothing worth teaching). */ val heard: String? = null,
)

/** Lower case, one spelling for أ/ا, ة/ه, ى/ي, no tashkeel, western digits. Same length as nothing in particular: only for comparing. */
fun normalizeArabic(s: String): String = buildString(s.length) {
    for (c in s.lowercase()) when (c) {
        in '\u064B'..'\u0652', '\u0640' -> Unit
        in '٠'..'٩' -> append('0' + (c - '٠'))
        'أ', 'إ', 'آ' -> append('ا'); 'ى', 'ئ' -> append('ي'); 'ة' -> append('ه'); 'ؤ' -> append('و'); '٫' -> append('.')
        else -> append(c)
    }
}

class ShoppingWords(items: List<CatalogItem>, learned: Map<String, String> = emptyMap()) {
    /** [strong] = the item's own name or a taught word; an alias with extra words around it is only a guess. */
    internal class Entry(val words: List<String>, val key: String, val measure: Measure, val strong: Boolean)
    private val byKey = items.associateBy { it.key }
    internal val entries: List<Entry> = (
        learned.mapNotNull { (w, k) -> byKey[k]?.let { Entry(tokens(w), k, it.measure, true) } } +
            items.flatMap { i -> listOf(i.nameAr, i.nameEn).map { Entry(tokens(it), i.key, i.measure, true) } + i.aliases.map { Entry(tokens(it), i.key, i.measure, false) } }
        ).filter { it.words.isNotEmpty() }.sortedWith(compareByDescending<Entry> { it.words.size }.thenByDescending { e -> e.words.sumOf { it.length } })
    internal val firstWords: Set<String> = entries.mapTo(HashSet()) { it.words[0] }
    /** Words that follow each other inside a name: "لب وسوداني" and "seeds and nuts" are one item. */
    internal val joined: Set<Pair<String, String>> = entries.flatMapTo(HashSet()) { e -> e.words.zipWithNext().filter { (_, b) -> b[0] == 'و' || b == "and" } }
}

private fun tokens(s: String): List<String> = normalizeArabic(s).split(*SEPARATORS).filter { it.isNotEmpty() }
private val SEPARATORS = charArrayOf(' ', '\t', '،', ',', ';', '؛', '\n', '\r', '-', '–', '(', ')', '«', '»', '"', ':', '!', '؟', '?', '/', '*', '•', '&', '\'', '’', '|')

private val FRACTIONS = mapOf("تمن" to .125, "ثمن" to .125, "ربع" to .25, "نص" to .5, "نصف" to .5, "half" to .5, "quarter" to .25, "½" to .5, "¼" to .25, "¾" to .75, "⅛" to .125)
private val NUMBERS = mapOf(
    "واحد" to 1, "واحده" to 1, "اتنين" to 2, "اثنين" to 2, "تلاته" to 3, "ثلاثه" to 3, "تلات" to 3, "تلت" to 3, "ثلاث" to 3, "اربعه" to 4, "اربع" to 4, "خمسه" to 5, "خمس" to 5, "سته" to 6, "ست" to 6,
    "سبعه" to 7, "سبع" to 7, "تمانيه" to 8, "تسعه" to 9, "تسع" to 9, "عشره" to 10, "عشر" to 10, "خمستاشر" to 15, "عشرين" to 20, "تلاتين" to 30, "اربعين" to 40, "خمسين" to 50, "ميه" to 100, "مايه" to 100, "ميتين" to 200,
    "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "ten" to 10, "twenty" to 20, "fifty" to 50,
)
private enum class Word { Kg, Gram, Litre, Pack, Piece, Bunch, Tray, Loaf, Money }
private val PAIRS = mapOf("كيلوين" to Word.Kg, "كيسين" to Word.Pack, "علبتين" to Word.Piece, "ازازتين" to Word.Piece, "حزمتين" to Word.Bunch, "كرتونتين" to Word.Tray, "لترين" to Word.Litre)
private val UNITS = mapOf(
    "كيلو" to Word.Kg, "ك" to Word.Kg, "kg" to Word.Kg, "kilo" to Word.Kg, "kilos" to Word.Kg, "جرام" to Word.Gram, "جم" to Word.Gram, "g" to Word.Gram, "gram" to Word.Gram, "grams" to Word.Gram,
    "لتر" to Word.Litre, "l" to Word.Litre, "liter" to Word.Litre, "litre" to Word.Litre, "liters" to Word.Litre, "litres" to Word.Litre,
    "كيس" to Word.Pack, "اكياس" to Word.Pack, "باكت" to Word.Pack, "باكو" to Word.Pack, "pack" to Word.Pack, "packs" to Word.Pack, "bag" to Word.Pack, "bags" to Word.Pack,
    "علبه" to Word.Piece, "علب" to Word.Piece, "ازازه" to Word.Piece, "ازايز" to Word.Piece, "box" to Word.Piece, "bottle" to Word.Piece, "bottles" to Word.Piece,
    "حزمه" to Word.Bunch, "حزم" to Word.Bunch, "bunch" to Word.Bunch, "bunches" to Word.Bunch, "كرتونه" to Word.Tray, "طبق" to Word.Tray, "tray" to Word.Tray,
    "رغيف" to Word.Loaf, "ارغفه" to Word.Loaf, "loaf" to Word.Loaf, "loaves" to Word.Loaf, "جنيه" to Word.Money, "ج" to Word.Money, "egp" to Word.Money, "pounds" to Word.Money,
)
private val IGNORED = ("هات هاتوا هاتي هاتلي هاتولي هاتوه عايز عايزه عايزين محتاج محتاجه محتاجين جيب جيبوا جيبي معاك معاكوا من في لو سمحت كمان بس يا لينا عندنا خلص ناقص ناقصنا " +
    "please get bring need we i some of a an the and also").split(' ').toSet()
/** "حمرا وناشفة" describes the same item: these never start a new one. */
private val DESCRIBES = ("ناشفه طازه كبيره كبير صغيره صغير حمرا احمر خضرا اخضر بيضا مستويه حلوه حلو نضيفه مقشره متقطعه متنضفه شرايح مكعبات مبشوره سايب مغلفه رخيصه حاميه حادقه قديمه خفيفه سمينه " +
    "محوجه ساده فاتح غامق وسط مجمده طريه red green fresh big small ripe firm sliced cheap large").split(' ').toSet()
private val URGENT = setOf("ضروري", "ضرورى", "بسرعه", "urgent", "urgently")

class ParseShoppingTextUseCase {
    operator fun invoke(text: String, words: ShoppingWords): List<ParsedItem> = clauses(text, words).mapNotNull { read(it, words) }

    private class Tok(val t: String, val raw: String)

    private fun String.isNumber() = isNotEmpty() && this[0].isDigit() && toDoubleOrNull() != null
    private fun isAmount(t: String) = t in FRACTIONS || t in NUMBERS || t in PAIRS || t in UNITS || t == "تربع" || t == "ارباع" || t.isNumber()
    private fun same(tok: String, word: String, first: Boolean) = tok == word || (first && tok.length > 3 && tok.startsWith("ال") && tok.substring(2) == word) ||
        (word[0] in 'a'..'z' && (tok == word + "s" || tok == word + "es"))
    private fun startsItem(t: String, w: ShoppingWords) = t in w.firstWords || (t.startsWith("ال") && t.drop(2) in w.firstWords) || (t.endsWith("s") && t.dropLast(1) in w.firstWords)

    private fun clauses(text: String, words: ShoppingWords): List<List<Tok>> {
        val out = mutableListOf<List<Tok>>(); var cur = mutableListOf<Tok>(); var hasItem = false
        fun close() { if (cur.isNotEmpty()) out += cur; cur = mutableListOf(); hasItem = false }
        fun amountFirst() = cur.firstOrNull { it.t !in IGNORED }?.let { isAmount(it.t) } == true
        for (line in text.split('،', ',', ';', '؛', '\n', '\r', '+')) {
            for (raw0 in line.split(*SEPARATORS)) {
                val raw1 = raw0.trimEnd('.'); if (raw1.isEmpty()) continue
                for (piece in splitDigits(raw1)) {
                    var t = normalizeArabic(piece); var raw = piece
                    if (t.isEmpty()) continue
                    val inName = cur.isNotEmpty() && (cur.last().t to t) in words.joined
                    if (!inName && (t == "و" || t == "and")) { if (hasItem) close(); continue }
                    val rest = t.drop(1)
                    if (!inName && t[0] == 'و' && rest.isNotEmpty() && !startsItem(t, words) && (rest.isNumber() || (t.length > 2 && (isAmount(rest) || hasItem || startsItem(rest, words) || rest in IGNORED)))) {
                        if (hasItem && rest !in DESCRIBES) close()
                        t = rest; if (t !in DESCRIBES) raw = raw.drop(1)
                    }
                    if (hasItem && !inName && (if (amountFirst()) isAmount(t) && !isAmount(cur.last().t) else isAmount(cur.last().t) && startsItem(t, words))) close()
                    cur += Tok(t, raw)
                    if (!isAmount(t) && t !in IGNORED && t !in URGENT && t != "ب" && !(t[0] == 'ب' && isAmount(t.drop(1)))) hasItem = true
                }
            }
            close()
        }
        return out
    }

    /** "2kg" / "٢كيلو" → "2", "kg". */
    private fun splitDigits(s: String): List<String> {
        val n = s.indexOfFirst { !(it.isDigit() || it == '.' || it == '٫') }
        return if (n > 0 && normalizeArabic(s.substring(n)) in UNITS) listOf(s.substring(0, n), s.substring(n)) else listOf(s)
    }

    private fun read(clause: List<Tok>, words: ShoppingWords): ParsedItem? {
        var at = -1
        val hit = words.entries.firstOrNull { e -> (0..clause.size - e.words.size).firstOrNull { i -> e.words.indices.all { same(clause[i + it].t, e.words[it], it == 0) } }?.also { at = it } != null }
        val rest = if (hit == null) clause else clause.filterIndexed { i, _ -> i < at || i >= at + hit.words.size }
        var number: Double? = null; var frac = 0.0; var fracAt = -1; var unitAt = -1; var unit: Word? = null; var urgent = false; val note = mutableListOf<String>()
        rest.forEachIndexed { i, tok ->
            var t = tok.t
            if (t == "ب") { unit = Word.Money; return@forEachIndexed }
            if (t[0] == 'ب' && t.length > 1 && t !in UNITS && isAmount(t.drop(1))) { t = t.drop(1); unit = Word.Money }
            when {
                t in PAIRS -> { unit = PAIRS[t]; number = 2.0 }
                (t == "تربع" || t == "ارباع") && number == 3.0 -> { number = null; frac = .75; fracAt = i }
                t in FRACTIONS -> { frac += FRACTIONS.getValue(t); if (fracAt < 0) fracAt = i }
                t in NUMBERS -> number = NUMBERS.getValue(t).toDouble()
                t.isNumber() -> number = t.toDouble()
                t in UNITS -> { if (unit != Word.Money) unit = UNITS[t]; if (unitAt < 0) unitAt = i }
                t in URGENT -> urgent = true
                t !in IGNORED -> note += tok.raw
            }
        }
        if (hit == null && note.isEmpty()) return null
        // "كريمة لوتس" only shares a side name with cream: don't guess, hand the words over
        val sure = hit != null && (hit.strong || note.isEmpty())
        val measure = if (sure) hit!!.measure else Measure.Pieces
        val n = number
        val quantity = if (n == null && frac == 0.0 && unit == null) measure.defaultQuantity else {
            // "كيلو ونص" = 1 + half, "نص كيلو" = half
            val v = (n ?: if (frac > 0 && !(unitAt in 0 until fracAt)) 0.0 else 1.0) + frac
            when (unit) {
                Word.Gram -> Quantity((n ?: 1.0) / 1000, QtyUnit.Kg)
                Word.Tray -> if (measure == Measure.Eggs) Quantity(v * 30, QtyUnit.Egg) else Quantity(v, QtyUnit.Piece)
                Word.Kg -> Quantity(v, QtyUnit.Kg); Word.Litre -> Quantity(v, QtyUnit.Litre); Word.Pack -> Quantity(v, QtyUnit.Pack); Word.Piece -> Quantity(v, QtyUnit.Piece)
                Word.Bunch -> Quantity(v, QtyUnit.Bunch); Word.Loaf -> Quantity(v, QtyUnit.Loaf); Word.Money -> Quantity(v, QtyUnit.Money)
                null -> Quantity(v, if (frac > 0) (if (measure.unit == QtyUnit.Litre) QtyUnit.Litre else QtyUnit.Kg) else measure.unit)
            }
        }
        if (quantity.amount <= 0) return null
        return if (sure) ParsedItem(hit!!.key, clause.subList(at, at + hit.words.size).joinToString(" ") { it.raw }, quantity, note.joinToString(" ").take(120), urgent)
        else ParsedItem(null, clause.filter { c -> hit != null && clause.indexOf(c) in at until at + hit.words.size || c.raw in note }.joinToString(" ") { it.raw }.take(40), quantity, "", urgent)
    }
}
