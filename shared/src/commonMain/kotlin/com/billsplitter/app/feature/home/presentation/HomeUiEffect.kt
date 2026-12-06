package com.billsplitter.app.feature.home.presentation

sealed interface HomeUiEffect {
    sealed interface Navigation : HomeUiEffect {
        data object ToScan : Navigation
        data object ToSettings : Navigation
        data object ToGroups : Navigation
    }
}
