/**
 * GroupSummaryUseCases — load the summaries and pick who should pay next.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.domain.usecase

import com.billsplitter.app.core.ui.formatDateTime
import com.billsplitter.app.core.ui.nowMs
import com.billsplitter.app.feature.groupsummary.domain.model.GroupSpending
import com.billsplitter.app.feature.groupsummary.domain.model.MemberDetail
import com.billsplitter.app.feature.groupsummary.domain.model.MemberSpending
import com.billsplitter.app.feature.groupsummary.domain.model.SummaryPeriod
import com.billsplitter.app.feature.groupsummary.domain.repository.GroupSummaryRepository

/** First day of the period in Cairo time; null = everything. */
internal fun SummaryPeriod.from(nowMs: Long): String? = if (this == SummaryPeriod.All) null else formatDateTime(nowMs + 2 * 3_600_000L).take(8) + "01"

class GetGroupSummaryUseCase(private val repository: GroupSummaryRepository) {
    suspend operator fun invoke(groupId: String, period: SummaryPeriod): Result<GroupSpending> = repository.group(groupId, period.from(nowMs()))
}

class GetMemberSummaryUseCase(private val repository: GroupSummaryRepository) {
    suspend operator fun invoke(groupId: String, memberId: String, period: SummaryPeriod): Result<MemberDetail> = repository.member(groupId, memberId, period.from(nowMs()))
}

/** Whoever owes the most: if they pay the next bill, the group evens out with fewer transfers. Null when everyone is even. */
class NextPayerUseCase {
    operator fun invoke(members: List<MemberSpending>): MemberSpending? = members.filter { it.balanceCents < 0 }.minByOrNull { it.balanceCents }
}
