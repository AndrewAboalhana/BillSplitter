package com.billsplitter.app.feature.people.presentation

sealed interface PeopleIntent {
    data class NameChanged(val text: String) : PeopleIntent
    data object AddClicked : PeopleIntent
    data class RemoveClicked(val id: String) : PeopleIntent
    data class SavedClicked(val id: String) : PeopleIntent
    data class SavedRemoved(val id: String) : PeopleIntent
    data object UnlockClicked : PeopleIntent
    data object NextClicked : PeopleIntent
    data object BackClicked : PeopleIntent
}
