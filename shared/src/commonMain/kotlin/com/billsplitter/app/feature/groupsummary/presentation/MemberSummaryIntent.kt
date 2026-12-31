/**
 * MemberSummaryIntent — user actions on a member's summary.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.presentation

sealed interface MemberSummaryIntent {
    data object Load : MemberSummaryIntent
    data object BackClicked : MemberSummaryIntent
}
