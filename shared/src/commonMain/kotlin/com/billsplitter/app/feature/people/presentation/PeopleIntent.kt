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
    /** Pro saved-name chip tapped (adds it) / long-pressed remove. */
    data class SavedClicked(val id: String) : PeopleIntent
    data class SavedRemoved(val id: String) : PeopleIntent
    /** Lapsed Pro: "جدّد Pro" under the blurred names. */
    data object UnlockClicked : PeopleIntent
    data object NextClicked : PeopleIntent
    data object BackClicked : PeopleIntent
}
