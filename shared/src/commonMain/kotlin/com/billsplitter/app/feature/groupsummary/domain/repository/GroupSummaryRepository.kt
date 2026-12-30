/**
 * GroupSummaryRepository — group and member totals. [from] = ISO day the period starts on, null = since the beginning.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.domain.repository

import com.billsplitter.app.feature.groupsummary.domain.model.GroupSpending
import com.billsplitter.app.feature.groupsummary.domain.model.MemberDetail

interface GroupSummaryRepository {
    suspend fun group(groupId: String, from: String?): Result<GroupSpending>
    suspend fun member(groupId: String, memberId: String, from: String?): Result<MemberDetail>
}
