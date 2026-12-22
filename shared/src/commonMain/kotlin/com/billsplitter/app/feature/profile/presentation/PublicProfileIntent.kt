/**
 * PublicProfileIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import com.billsplitter.app.feature.profile.domain.model.ReportReason

sealed interface PublicProfileIntent {
    data class Open(val username: String) : PublicProfileIntent
    data object BackClicked : PublicProfileIntent
    data object MenuClicked : PublicProfileIntent
    data object ReportClicked : PublicProfileIntent
    data class ReportReasonPicked(val reason: ReportReason) : PublicProfileIntent
    data object BlockClicked : PublicProfileIntent
    data object BlockConfirmed : PublicProfileIntent
    data object AddToGroupClicked : PublicProfileIntent
    data class GroupPicked(val groupId: String, val groupName: String) : PublicProfileIntent
    data object PayLinkClicked : PublicProfileIntent
    data class SharedGroupClicked(val groupId: String) : PublicProfileIntent
    data object DialogDismissed : PublicProfileIntent
}
