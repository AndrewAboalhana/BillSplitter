/**
 * HomeBillsIntent — every action in «فواتير البيت».
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.bills

import com.billsplitter.app.feature.household.domain.model.HomeBillDraft
import com.billsplitter.app.feature.household.domain.model.NudgeTime

internal sealed interface HomeBillsIntent {
    data object Refresh : HomeBillsIntent
    data object Hidden : HomeBillsIntent
    data object BackClicked : HomeBillsIntent
    data object TurnOnClicked : HomeBillsIntent
    data object ToastClicked : HomeBillsIntent
    data object SheetClosed : HomeBillsIntent

    data object AddClicked : HomeBillsIntent
    data class KindPicked(val kind: String) : HomeBillsIntent
    data class BillClicked(val id: String) : HomeBillsIntent

    // Edit
    data class EditClicked(val id: String) : HomeBillsIntent
    data class AmountChanged(val text: String) : HomeBillsIntent
    data class PersonToggled(val memberId: String) : HomeBillsIntent
    data class DayMoved(val days: Int) : HomeBillsIntent
    data class DraftChanged(val change: HomeBillDraft.() -> HomeBillDraft) : HomeBillsIntent
    data object SaveClicked : HomeBillsIntent
    data object RemoveClicked : HomeBillsIntent

    // Pay, claim, remind
    data class PayClicked(val id: String) : HomeBillsIntent
    data class PayAmountChanged(val text: String) : HomeBillsIntent
    data class Paid(val split: Boolean) : HomeBillsIntent
    data class ClaimClicked(val id: String) : HomeBillsIntent
    data class RemindClicked(val id: String) : HomeBillsIntent
    data class RemindTimePicked(val time: NudgeTime) : HomeBillsIntent
    data class RemindTextPicked(val polite: Boolean) : HomeBillsIntent
    data object RemindSent : HomeBillsIntent
}
