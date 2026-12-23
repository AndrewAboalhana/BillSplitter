/**
 * RecapCopy
 *
 * Every sentence in the recap (AR + EN). Gender-neutral about other people: we only know their names.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.profile.presentation.localDigits
import com.billsplitter.app.feature.recap.domain.model.Recap
import com.billsplitter.app.feature.recap.domain.model.RecapCalendar
import com.billsplitter.app.feature.recap.domain.model.RecapPersona

internal object RecapCopy {
    private val arMonths = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    private val enMonths = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val arShort = listOf("ينا", "فبر", "مار", "أبر", "ماي", "يون", "يول", "أغس", "سبت", "أكت", "نوف", "ديس")
    private val arDays = listOf("السبت", "الأحد", "الاتنين", "التلات", "الأربع", "الخميس", "الجمعة")
    private val enDays = listOf("Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday")

    fun month(m: Int): String = tr(arMonths[m - 1], enMonths[m - 1])
    fun monthShort(m: Int): String = tr(arShort[m - 1], enMonths[m - 1].take(3))
    fun weekday(y: Int, m: Int, d: Int): String = RecapCalendar.weekdayFromSaturday(y, m, d).let { tr(arDays[it], enDays[it]) }

    /** 18460 → "١٨٬٤٦٠" / "18,460". */
    fun amount(n: Long): String {
        val s = n.toString().reversed().chunked(3).joinToString(if (I18n.isRtl) "٬" else ",").reversed()
        return localDigits(s)
    }

    /** Arabic counted noun: 1 = [one], 2 = [two], 3–10 = "N [few]", else "N [many]". */
    fun ar(n: Int, one: String, two: String, few: String, many: String): String = when {
        n == 1 -> one
        n == 2 -> two
        n % 100 in 3..10 -> "${localDigits(n)} $few"
        else -> "${localDigits(n)} $many"
    }

    private fun en(n: Int, noun: String): String = if (n == 1) "1 $noun" else "$n ${noun}s"

    /** Arabic only. */
    fun persons(n: Int): String = ar(n, "واحد", "اتنين", "ناس", "واحد")
    fun times(n: Int): String = tr(ar(n, "مرة واحدة", "مرتين", "مرات", "مرة"), if (n == 1) "once" else "$n times")
    fun bills(n: Int): String = tr(ar(n, "فاتورة", "فاتورتين", "فواتير", "فاتورة"), en(n, "bill"))
    fun outings(n: Int): String = tr(ar(n, "خروجة واحدة", "خروجتين", "خروجات", "خروجة"), en(n, "outing"))

    /** The noun alone, next to a giant number. */
    fun billsNoun(n: Int): String = tr(if (n % 100 in 3..10) "فواتير" else "فاتورة", if (n == 1) "bill" else "bills")
    fun timesNoun(n: Int): String = tr(if (n % 100 in 3..10) "مرات" else "مرة", if (n == 1) "time" else "times")

    fun label(r: Recap): String = tr("قسمتك", "Your Split") + " · " + (r.period.month?.let(::month) ?: localDigits(r.period.year))

    /** Year as the two rows of the logo-style digits. */
    fun yearRows(year: Int): Pair<String, String> = localDigits(year).let { it.take(2) to it.drop(2) }

    fun personaTitle(p: RecapPersona): String = when (p) {
        RecapPersona.Bank -> tr("البنك المتنقّل", "The Walking Bank")
        RecapPersona.Settler -> tr("سريع التسوية", "The Fast Settler")
        RecapPersona.Host -> tr("كبير القعدة", "Head of the Table")
        RecapPersona.Night -> tr("ملك السهرة", "The All-Nighter")
        RecapPersona.Regular -> tr("زبون المكان", "The Regular")
        RecapPersona.Duo -> tr("نص الدويتو", "Half of a Duo")
        RecapPersona.Fair -> tr("ميزان العدل", "The Fair Splitter")
    }

    fun personaLine(r: Recap): String = when (r.persona) {
        RecapPersona.Bank -> tr(
            "دفعت الأول في ${bills(r.firstPayer)} من ${localDigits(r.bills)}، وبعدين قلت «حاسبوني براحتكم».",
            "You paid first on ${r.firstPayer} of ${r.bills} bills, then said “no rush”.",
        )
        RecapPersona.Settler -> tr("سوّيت حسابك ${times(r.settled)}. محدش لحق يفكّرك.", "You settled up ${times(r.settled)}. Nobody got to remind you.")
        RecapPersona.Host -> tr("أكبر ترابيزة ليك كان عليها ${localDigits(r.biggestTable)}، والحساب طلع مظبوط.", "Your biggest table had ${r.biggestTable} people, and the bill still added up.")
        RecapPersona.Night -> tr("خرجت في ${localDigits(r.litDays)} يوم، وفيهم ليلة بكذا فاتورة.", "You went out on ${r.litDays} days, and one of them took several bills.")
        RecapPersona.Regular -> tr("${r.place?.name.orEmpty()} ${times(r.place?.count ?: 0)}. مبقتش محتاج المنيو.", "${r.place?.name.orEmpty()}, ${times(r.place?.count ?: 0)}. You don't need the menu any more.")
        RecapPersona.Duo -> tr("${bills(r.partner?.count ?: 0)} من ${localDigits(r.bills)} كانت مع ${r.partner?.name.orEmpty()}.", "${r.partner?.count ?: 0} of ${r.bills} bills were with ${r.partner?.name.orEmpty()}.")
        RecapPersona.Fair -> tr("${bills(r.bills)}، وكل واحد دفع اللي عليه بالظبط.", "${bills(r.bills)}, and everyone paid exactly their part.")
    }

    fun partnerLine(r: Recap): String {
        val p = r.partner ?: return ""
        return if (p.count * 100 >= r.bills * 45) tr("نص فواتير السنة كانت مع ${p.name}. الباقيين بيسألوا عليك.", "Half of your year was with ${p.name}. The others are asking about you.")
        else tr("أكتر اسم اتكرر في فواتيرك. الباقيين بيسألوا عليك.", "No name shows up more on your bills. The others are asking about you.")
    }

    fun bestDayLine(r: Recap): String {
        val b = r.bestDay ?: return ""
        val date = tr("${weekday(r.period.year, b.month, b.day)} ${localDigits(b.day)} ${month(b.month)}", "${weekday(r.period.year, b.month, b.day)}, ${month(b.month)} ${b.day}")
        return if (b.bills >= 2) tr("$date: ${bills(b.bills)} في ليلة واحدة. محدش نسيها.", "$date: ${bills(b.bills)} in one night. Nobody forgot it.")
        else tr("آخر ليلة منوّرة: $date.", "The last lit night: $date.")
    }

    /** Biggest month and its own sentence. */
    fun topMonthLine(r: Recap): String {
        val i = r.months.indices.maxByOrNull { r.months[it].cents } ?: return ""
        val v = amount(r.months[i].cents / 100)
        val tail = if (i == 6 || i == 7) tr("الساحل بقى.", "Summer, obviously.") else tr("كان شهر تقيل.", "That was a big one.")
        return tr("${month(i + 1)} لوحده $v. $tail", "${month(i + 1)} alone took $v. $tail")
    }

    fun tableLine(r: Recap): String {
        val n = r.newcomer
        if (n != null) return tr("أول قعدة مع ${n.first} كانت في ${month(n.second)}، ومن ساعتها مفيش شهر فات من غيرها.", "You first sat down with ${n.first} in ${month(n.second)}, and haven't skipped a month since.")
        return tr("أقرب كرسي ليك كان ${r.topPeople.firstOrNull()?.name.orEmpty()}.", "The closest seat was ${r.topPeople.firstOrNull()?.name.orEmpty()}'s.")
    }

    fun monthCompare(r: Recap): String {
        val m = r.period.month ?: return ""
        val prev = r.prevBills ?: return outings(r.bills)
        val name = month(RecapCalendar.previousMonth(m)); val d = r.bills - prev
        return when {
            d > 0 -> tr("${outings(r.bills)}، ${localDigits(d)} أكتر من $name", "${outings(r.bills)}, $d more than $name")
            d < 0 -> tr("${outings(r.bills)}، ${localDigits(-d)} أقل من $name", "${outings(r.bills)}, ${-d} fewer than $name")
            else -> tr("${outings(r.bills)}، زي $name بالظبط", "${outings(r.bills)}, same as $name")
        }
    }

    fun monthNight(r: Recap): String? {
        val b = r.bestDay ?: return null
        val d = tr("${weekday(r.period.year, b.month, b.day)} ${localDigits(b.day)}", "${weekday(r.period.year, b.month, b.day).take(3)} ${b.day}")
        return if (r.bestDayTitle.isBlank()) d else tr("$d في ${r.bestDayTitle}", "$d, ${r.bestDayTitle}")
    }

    fun shareText(r: Recap): String = tr("دي قسمتي في ${r.period.month?.let(::month) ?: localDigits(r.period.year)} على Split", "My ${r.period.month?.let(::month) ?: r.period.year} on Split")
}
