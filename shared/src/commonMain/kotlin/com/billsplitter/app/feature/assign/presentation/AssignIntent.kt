package com.billsplitter.app.feature.assign.presentation

sealed interface AssignIntent {
    data class PersonToggled(val itemId: String, val personId: String) : AssignIntent
    data object SplitAllClicked : AssignIntent
    data object NextClicked : AssignIntent
    data object BackClicked : AssignIntent
}
