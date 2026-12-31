/**
 * HomeWords — short phrases shared by the home screens and the widgets.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.model

import com.billsplitter.app.core.i18n.tr

/** "إنت أو كريم" / "كريم وسارة". */
internal fun joinNames(names: List<String>, or: Boolean = false): String = (if (or) tr(" أو ", " or ") else tr(" و", " and ")).let { last ->
    if (names.size < 3) names.joinToString(last) else tr(names.joinToString(last), names.dropLast(1).joinToString(", ") + last + names.last())
}

/** "حاجة واحدة", "حاجتين", "3 حاجات", "12 حاجة". */
internal fun thingsLabel(n: Int): String = when { n == 1 -> tr("حاجة واحدة", "1 thing"); n == 2 -> tr("حاجتين", "2 things"); n <= 10 -> tr("$n حاجات", "$n things"); else -> tr("$n حاجة", "$n things") }

/** "Today", "Tomorrow", "In 5 days", "3 days late". */
internal fun whenLabel(d: Int): String = when {
    d < -2 -> if (-d <= 10) tr("متأخرة ${-d} أيام", "${-d} days late") else tr("متأخرة ${-d} يوم", "${-d} days late")
    d == -2 -> tr("متأخرة يومين", "2 days late"); d == -1 -> tr("كانت امبارح", "Was due yesterday"); d == 0 -> tr("النهارده", "Today"); d == 1 -> tr("بكرة", "Tomorrow"); d == 2 -> tr("بعد يومين", "In 2 days")
    d <= 10 -> tr("بعد $d أيام", "In $d days"); else -> tr("بعد $d يوم", "In $d days")
}

/** Who it is on, in a few words. Me first. */
internal fun peopleLine(people: List<BillPerson>, shared: Boolean, paid: Int, claimed: BillPerson?): String {
    val names = people.sortedByDescending { it.isMe }.map { if (it.isMe) tr("إنت", "You") else it.name }
    return when {
        claimed != null -> if (claimed.isMe) tr("إنت هتدفعها", "You're paying it") else tr("${claimed.name} هيدفعها", "${claimed.name} is paying it")
        people.size < 2 -> if (people.firstOrNull()?.isMe == true) tr("عليك", "Yours") else tr("على ", "") + names.firstOrNull().orEmpty()
        shared -> tr("دفع $paid من ${people.size}", "$paid of ${people.size} paid")
        names.size > 3 -> tr("أي حد من ${names.size}", "Any of ${names.size}")
        else -> joinNames(names, or = true)
    }
}
