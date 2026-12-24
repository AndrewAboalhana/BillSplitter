/**
 * SettleModels — what the "Settle up" screen knows about my groups, and the lines it shows.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settle.domain.model

import com.billsplitter.app.feature.groups.domain.model.Member

/** "I paid" waiting for the receiver's answer. */
data class SettleClaim(val id: String, val fromId: String, val toId: String, val amountCents: Long, /** Not asked again today yet. */ val canNudge: Boolean)

/** One of my groups with every member's balance (positive = is owed). */
data class SettleGroup(
    val id: String,
    val name: String,
    val icon: String,
    val currency: String,
    val iOwn: Boolean,
    val members: List<Member>,
    val claims: List<SettleClaim>,
    /** Members I already reminded today. */
    val remindedIds: Set<String> = emptySet(),
) {
    val myBalanceCents: Long get() = members.firstOrNull { it.isMe }?.balanceCents ?: 0L
}

enum class SettleKind {
    /** I owe [SettleLine.person]. */
    Pay,
    /** I said I paid; waiting for [SettleLine.person] to confirm. */
    PayWaiting,
    /** [SettleLine.person] owes me. */
    Owed,
    /** [SettleLine.person] says they paid; my answer is needed. */
    Answer,
}

/** One person row inside a group card. */
data class SettleLine(
    val groupId: String,
    val groupName: String,
    val currency: String,
    val person: Member,
    val amountCents: Long,
    val kind: SettleKind,
    val claim: SettleClaim? = null,
    val remindedToday: Boolean = false,
) {
    val key: String get() = "$groupId/${person.id}/${claim?.id.orEmpty()}"
}

enum class ClaimResult { Waiting, Recorded }
