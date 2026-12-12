package com.billsplitter.app.feature.pro.presentation

sealed interface ProIntent {
    data object SubscribeClicked : ProIntent
    data object RestoreClicked : ProIntent
    data object ManageClicked : ProIntent
    data object SignInClicked : ProIntent
    data object BackClicked : ProIntent
}
