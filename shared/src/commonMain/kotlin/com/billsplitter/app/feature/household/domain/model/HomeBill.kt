/**
 * HomeBill — «فواتير البيت»: one bill on one person, on several where anyone may pay, or a share each. Money is integer cents.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.model

data class HomeMember(val id: String, val userId: String?, val name: String, val avatarUrl: String?, val isMe: Boolean)

data class BillPayment(val memberId: String, val cents: Long)

data class HomeBill(
    val id: String, val kind: String, val name: String, val cents: Long?, /** ISO day. */ val due: String, val monthly: Boolean, val shared: Boolean, val onlyUs: Boolean, val autoRemind: Boolean,
    val createdBy: String?, val claimedBy: String?, val cycle: Int, val prevCents: Long?, val nudgedToday: Boolean, val people: List<String>, val paid: List<BillPayment>, /** Days until due; negative = late. */ val daysLeft: Int,
) {
    fun hasPaid(memberId: String): Boolean = paid.any { it.memberId == memberId }
    /** Who still has to pay. */
    val waiting: List<String> get() = people.filter { !hasPaid(it) }
    /** What one person pays: the whole amount, or their share (the first ones carry the odd cents, like the server). Null = not known yet. */
    fun owedBy(memberId: String): Long? {
        val total = cents ?: return null
        if (!shared || people.isEmpty()) return total
        val i = people.indexOf(memberId); if (i < 0) return null
        return total / people.size + if (i < total % people.size) 1 else 0
    }
    val leftCents: Long get() = ((cents ?: 0L) - paid.sumOf { it.cents }).coerceAtLeast(0L)
    /** I can press "I paid" now: it is on me, not paid by me, and nobody else took it. */
    fun isMine(me: String?): Boolean = me != null && me in waiting && (claimedBy == null || claimedBy == me)
}

data class PaidBill(val kind: String, val name: String, val cents: Long, val by: List<String>)

data class HomeBills(val isHome: Boolean, val writable: Boolean, val currency: String, val today: String, val bills: List<HomeBill> = emptyList(), val done: List<PaidBill> = emptyList(), val members: List<HomeMember> = emptyList()) {
    val me: HomeMember? get() = members.firstOrNull { it.isMe }
    fun member(id: String?): HomeMember? = members.firstOrNull { it.id == id }
    /** This month's bills (a monthly bill already paid sits about a month away). */
    val soon: List<HomeBill> get() = bills.filter { it.daysLeft < 28 }
    val leftCents: Long get() = soon.sumOf { it.leftCents }
    val paidCents: Long get() = done.sumOf { it.cents } + bills.sumOf { b -> b.paid.sumOf { it.cents } }
}

data class HomeBillDraft(
    val id: String? = null, val kind: String, val name: String, val cents: Long? = null, val due: String, val monthly: Boolean = true, val shared: Boolean = false,
    val onlyUs: Boolean = false, val autoRemind: Boolean = true, val people: List<String>,
)

data class PayResult(val closed: Boolean, val nextDue: String?)

enum class NudgeTime(val key: String) { Now("now"), Evening("evening"), DueDay("due_day") }

/** Whole days from ISO day [a] to [b]. */
internal fun daysBetween(a: String, b: String): Int = (epochDay(b) - epochDay(a)).toInt()

internal fun epochDay(iso: String): Long {
    val y0 = iso.substring(0, 4).toLong(); val m = iso.substring(5, 7).toLong(); val d = iso.substring(8, 10).toLong()
    val y = if (m <= 2) y0 - 1 else y0; val era = y / 400; val yoe = y - era * 400
    val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + d - 1
    return era * 146097 + (yoe * 365 + yoe / 4 - yoe / 100 + doy) - 719468
}
