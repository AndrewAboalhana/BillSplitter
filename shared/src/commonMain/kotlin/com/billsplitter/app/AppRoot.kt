package com.billsplitter.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import com.billsplitter.app.core.ui.SplashScreen
import com.billsplitter.app.feature.home.presentation.HomeScreen
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.navigation.AppNavigator
import com.billsplitter.app.core.navigation.Route
import com.billsplitter.app.core.platform.PlatformBackHandler
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.feature.assign.presentation.AssignScreen
import com.billsplitter.app.feature.people.presentation.PeopleScreen
import com.billsplitter.app.feature.scan.presentation.ScanScreen
import com.billsplitter.app.feature.settings.presentation.SettingsScreen
import com.billsplitter.app.feature.summary.presentation.SummaryScreen
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.runtime.CompositionLocalProvider
import com.billsplitter.app.core.ui.LocalApiBadge
import com.billsplitter.app.feature.settings.presentation.ApiBadgeViewModel

/** Shared entry point for both platforms. Android: setContent { AppRoot() }. iOS: ComposeUIViewController { AppRoot() }. */
@Composable
fun AppRoot() {
    AppTheme {
        var showSplash by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) { delay(1200); showSplash = false }
        if (showSplash) { SplashScreen(); return@AppTheme }

        val navigator = koinInject<AppNavigator>()
        val stack by navigator.stack.collectAsStateWithLifecycle()
        PlatformBackHandler(enabled = stack.size > 1) { navigator.back() }

        val badge by koinViewModel<ApiBadgeViewModel>().badge.collectAsStateWithLifecycle()
        CompositionLocalProvider(LocalApiBadge provides badge) {
            when (stack.last()) {
                Route.Home -> HomeScreen(
                    onNavigateToScan = { navigator.navigate(Route.Scan) },
                    onNavigateToSettings = { navigator.navigate(Route.Settings) },
                )
                Route.Scan -> ScanScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToPeople = { navigator.navigate(Route.People) },
                    onNavigateToSettings = { navigator.navigate(Route.Settings) },
                )
                Route.People -> PeopleScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToAssign = { navigator.navigate(Route.Assign) },
                )
                Route.Assign -> AssignScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToSummary = { navigator.navigate(Route.Summary) },
                )
                Route.Summary -> SummaryScreen(
                    onNavigateBack = navigator::back,
                    onNewBill = { navigator.resetTo(Route.Home) },
                )
                Route.Settings -> SettingsScreen(onNavigateBack = navigator::back)
            }
        }
    }
}
