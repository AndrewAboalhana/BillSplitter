/**
 * RecapIntent — story navigation, share, card finish.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

sealed interface RecapIntent {
    data object Load : RecapIntent
    data object Next : RecapIntent
    data object Previous : RecapIntent
    data object CloseClicked : RecapIntent
    data object ShareClicked : RecapIntent
    data object ProClicked : RecapIntent
    data class FinishPicked(val finish: RecapFinish) : RecapIntent
}
