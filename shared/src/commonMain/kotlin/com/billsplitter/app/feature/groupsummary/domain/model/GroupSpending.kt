/**
 * GroupSpending — who paid what in a group, and what one member's numbers are made of. Money is integer cents.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.domain.model

data class MemberSpending(
    val id: String, val name: String, val isMe: Boolean, val avatarUrl: String?,
    val paidCents: Long, val shareCents: Long,
    /** After settlements, whatever the period: + the group owes them, - they owe. */
    val balanceCents: Long,
)

data class GroupSpending(val name: String, val currency: String, val totalCents: Long, val expenseCount: Int, val members: List<MemberSpending>)

/** [category] = SpendCategory key guessed from the title. */
data class PaidExpense(val id: String, val title: String, val date: String, val category: String, val cents: Long, val totalCents: Long)

/** [kind] = item / service / vat / other. */
data class SharePart(val kind: String, val name: String, val units: Double, val cents: Long)

data class ShareExpense(val id: String, val title: String, val date: String, val category: String, val cents: Long, val people: Int, val parts: List<SharePart>)

/** + = sent to [name], - = received from them. */
data class MemberTransfer(val name: String, val cents: Long)

data class MemberDetail(
    val paidCents: Long, val shareCents: Long, val balanceCents: Long,
    val paid: List<PaidExpense>, val share: List<ShareExpense>, val transfers: List<MemberTransfer>,
)

enum class SummaryPeriod { All, Month }
