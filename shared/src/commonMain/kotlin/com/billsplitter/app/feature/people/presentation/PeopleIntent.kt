/**
 * PeopleIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.people.presentation

sealed interface PeopleIntent {
    data class NameChanged(val text: String) : PeopleIntent
    data object AddClicked : PeopleIntent
    data class RemoveClicked(val id: String) : PeopleIntent
    /** "ده أنا" chip on a row (tap again to clear). */
    data class MeClicked(val id: String) : PeopleIntent
    data object NextClicked : PeopleIntent
    data object BackClicked : PeopleIntent
}
