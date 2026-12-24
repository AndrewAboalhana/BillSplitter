/**
 * SettleIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settle.presentation

import com.billsplitter.app.feature.settle.domain.model.SettleLine

sealed interface SettleIntent {
    data object Refresh : SettleIntent
    data object RetryClicked : SettleIntent
    data object BackClicked : SettleIntent
    data class PayClicked(val line: SettleLine) : SettleIntent
    data object PayConfirmed : SettleIntent
    data object CopyInstapayClicked : SettleIntent
    data class ReceivedClicked(val line: SettleLine) : SettleIntent
    data object ReceivedConfirmed : SettleIntent
    data class NotReceivedClicked(val line: SettleLine) : SettleIntent
    data class RemindClicked(val line: SettleLine) : SettleIntent
    data class WaitingClicked(val line: SettleLine) : SettleIntent
    data object NudgeClicked : SettleIntent
    data object CancelClaimClicked : SettleIntent
    data object DialogDismissed : SettleIntent
}
