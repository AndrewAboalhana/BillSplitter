/**
 * GroupsRepository
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.repository

import com.billsplitter.app.feature.groups.domain.ExpensePart
import com.billsplitter.app.feature.groups.domain.model.GroupDetail
import com.billsplitter.app.feature.groups.domain.model.GroupSummary
import com.billsplitter.app.feature.groups.domain.model.InvitePreview
import kotlinx.coroutines.flow.StateFlow

interface GroupsRepository {
    /** Group opened in the detail / add-expense screens (shared like BillRepository; ViewModels observe, never copy). */
    val activeGroupId: StateFlow<String?>
    fun openGroup(id: String)

    suspend fun listGroups(): Result<List<GroupSummary>>
    suspend fun getGroup(id: String): Result<GroupDetail>
    /** Only my balance in the group, in cents. One request, where [getGroup] needs about six. */
    suspend fun getMyBalance(id: String): Result<Long>
    suspend fun createGroup(name: String, icon: String = "sparkle"): Result<String>
    suspend fun addGhostMember(groupId: String, name: String): Result<String>
    /** Returns the plain invite code (shown once). [ghostMemberId] makes it a "claim this name" invite. */
    suspend fun createInvite(groupId: String, ghostMemberId: String? = null): Result<String>
    suspend fun revokeInvites(groupId: String): Result<Unit>
    suspend fun previewInvite(code: String): Result<InvitePreview>
    suspend fun joinGroup(code: String): Result<String>
    suspend fun leaveGroup(groupId: String): Result<Unit>
    /** true = deleted, false = kept as a name-only member because the balances still need their history. */
    /** Reminder notifications (push) to [memberId], or to everyone who owes when null. Returns how many were sent. */
    suspend fun sendReminders(groupId: String, memberId: String?): Result<Int>
    suspend fun removeMember(groupId: String, memberId: String): Result<Boolean>
    /** [parts] = what the shares are made of (by-items expenses); best effort, the expense is saved without them too. */
    suspend fun createExpense(groupId: String, title: String, amountCents: Long, payers: Map<String, Long>, splits: Map<String, Long>, parts: List<ExpensePart> = emptyList()): Result<Unit>
    suspend fun deleteExpense(expenseId: String): Result<Unit>
    suspend fun setGroupDueDate(groupId: String, isoDate: String?): Result<Unit>
    suspend fun setInstapayAddress(address: String): Result<Unit>
    suspend fun getMyInstapayAddress(): Result<String>
    suspend fun recordSettlement(groupId: String, fromId: String, toId: String, amountCents: Long): Result<Unit>

    /** Title of an expense with the same amount added to [groupId] in the last 24 h, or null (duplicate warning). */
    suspend fun findRecentSameAmount(groupId: String, amountCents: Long): Result<String?> = Result.success(null)
}
