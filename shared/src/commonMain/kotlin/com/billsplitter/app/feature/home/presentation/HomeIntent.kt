/**
 * HomeIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.home.presentation

sealed interface HomeIntent {
    data object NewBillClicked : HomeIntent
    data object ManualEntryClicked : HomeIntent
    data object SettingsClicked : HomeIntent
    data object GroupsClicked : HomeIntent
}
