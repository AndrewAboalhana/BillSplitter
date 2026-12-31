/**
 * GroupSummarySession — the member opened from the group summary, handed to the member screen.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.domain

import com.billsplitter.app.feature.groupsummary.domain.model.MemberSpending
import com.billsplitter.app.feature.groupsummary.domain.model.SummaryPeriod
import kotlinx.coroutines.flow.MutableStateFlow

data class OpenedMember(val groupId: String, val groupName: String, val currency: String, val member: MemberSpending, val period: SummaryPeriod)

class GroupSummarySession {
    val opened = MutableStateFlow<OpenedMember?>(null)
}
