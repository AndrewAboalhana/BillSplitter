/**
 * GroupModels
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.model

/** [icon] = backend key ("sparkle" / "home" / "receipt" / "activity"), see core/ui/GroupIcons. */
data class GroupSummary(
    val id: String, val name: String, val currency: String, val memberCount: Int, val icon: String = "sparkle",
    /** Expenses in the group (null = backend didn't return it). */
    val expenseCount: Int? = null,
    /** The signed-in user owns this group (the free cap counts owned groups only). */
    val iOwn: Boolean = false,
)

data class Member(
    val id: String,
    val name: String,
    /** Added by name only (no account) or a former user whose account/membership ended. */
    val isGhost: Boolean,
    val isMe: Boolean,
    val isOwner: Boolean,
    /** Positive: the group owes this member. Negative: this member owes the group. */
    val balanceCents: Long,
    /** InstaPay address the member chose to share with the group (null for name-only members). */
    val instapayAddress: String? = null,
    /** Public @username when the member has an account and picked one (tap opens their profile). */
    val username: String? = null,
    /** Profile photo URL (null = initial). */
    val avatarUrl: String? = null,
)

data class GroupExpense(
    val id: String,
    val title: String,
    val amountCents: Long,
    val paidById: String,
    val paidByName: String,
    val date: String,
    val canDelete: Boolean,
    /** Who added it, when that's not the payer (any member can add expenses). */
    val addedByName: String? = null,
    /** Who paid how much (name → cents); shown when the row is expanded. */
    val payers: List<Pair<String, Long>> = emptyList(),
    /** Each member's share (name → cents); shown when the row is expanded. */
    val shares: List<Pair<String, Long>> = emptyList(),
)

data class GroupSettlement(val id: String, val fromName: String, val toName: String, val amountCents: Long, val date: String)

data class GroupDetail(
    val id: String,
    val name: String,
    val currency: String,
    val members: List<Member>,
    val expenses: List<GroupExpense>,
    val settlements: List<GroupSettlement>,
    val myMemberId: String,
    val iAmOwner: Boolean,
    /** ISO date (yyyy-MM-dd) the owner wants everyone settled by. */
    val dueDate: String? = null,
    /** false = Pro lapsed and this is not the one free group: view only. */
    val writable: Boolean = true,
)

/** Suggested payment that settles part of the group's debts. */
data class Transfer(val fromId: String, val toId: String, val amountCents: Long)

data class InvitePreview(
    val groupId: String,
    val groupName: String,
    val memberCount: Int,
    /** Set when the invite is for a specific name-only member ("you are Mina"). */
    val ghostName: String?,
    val alreadyMember: Boolean,
    /** Who created the invite ("كريم عازمك"); null on older backends. */
    val inviterName: String? = null,
)
