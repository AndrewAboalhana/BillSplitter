/**
 * AppRoot
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app

import androidx.compose.animation.togetherWith
import kotlinx.coroutines.flow.first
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ResetBillUseCase
import com.billsplitter.app.core.ui.toInputText
import com.billsplitter.app.feature.bill.domain.repository.BillRepository
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.groups.domain.GroupScanSession
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.runtime.CompositionLocalProvider
import com.billsplitter.app.core.ui.LocalAccountBadge
import com.billsplitter.app.core.ui.LocalSettingsAction
import com.billsplitter.app.core.deeplink.PendingInvite
import com.billsplitter.app.feature.auth.presentation.AuthScreen
import com.billsplitter.app.feature.groups.presentation.AddExpenseScreen
import com.billsplitter.app.feature.groups.presentation.GroupDetailScreen
import com.billsplitter.app.feature.groups.presentation.GroupsScreen
import com.billsplitter.app.feature.groups.presentation.JoinGroupScreen
import com.billsplitter.app.feature.settings.presentation.AccountBadgeViewModel
import com.billsplitter.app.core.ui.AppTab
import com.billsplitter.app.core.ui.LocalTabAction
import com.billsplitter.app.feature.history.presentation.HistoryScreen
import com.billsplitter.app.feature.onboarding.domain.IsOnboardingSeenUseCase
import com.billsplitter.app.feature.onboarding.presentation.OnboardingScreen

/** Shared entry point for both platforms. Android: setContent { AppRoot() }. iOS: ComposeUIViewController { AppRoot() }. */
@Composable
fun AppRoot() {
    val themeMode by koinInject<com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase>()().collectAsStateWithLifecycle()
    AppTheme(themeMode.theme) {
        var showSplash by remember { mutableStateOf(true) }
        val pushRegistrar = koinInject<com.billsplitter.app.core.push.PushRegistrar>()
        LaunchedEffect(Unit) { pushRegistrar.start() }
        // Admin stats: last seen / platform / build (best effort, see TrackSessionUseCase).
        val trackSession = koinInject<com.billsplitter.app.feature.session.domain.usecase.TrackSessionUseCase>()
        LaunchedEffect(Unit) { trackSession() }
        val homeVm: com.billsplitter.app.feature.home.presentation.HomeViewModel = org.koin.compose.viewmodel.koinViewModel()
        val onboardingSeen = koinInject<IsOnboardingSeenUseCase>()
        val startNavigator = koinInject<AppNavigator>()
        LaunchedEffect(Unit) {
            if (!onboardingSeen()) startNavigator.resetTo(Route.Onboarding)
            // Keep the splash until Home's first data (groups, balances, offers) is in, so Home doesn't jump.
            // Same root-scoped instance HomeScreen gets later; capped at 4 s for slow networks.
            delay(900)
            kotlinx.coroutines.withTimeoutOrNull(3_100) { homeVm.uiState.first { it.ready } }
            showSplash = false
        }
        if (showSplash) { SplashScreen(); return@AppTheme }

        // Force / soft update (checked during the splash; failures never block).
        val updateVm: com.billsplitter.app.feature.update.presentation.UpdateViewModel = org.koin.compose.viewmodel.koinViewModel()
        val update by updateVm.uiState.collectAsStateWithLifecycle()
        val uri = androidx.compose.ui.platform.LocalUriHandler.current
        com.billsplitter.app.core.base.CollectEffects(updateVm.effect) { e ->
            when (e) { is com.billsplitter.app.feature.update.presentation.UpdateUiEffect.Ui.OpenUrl -> runCatching { uri.openUri(e.url) } }
        }
        // Features switched off from the dashboard: entry points show a short toast instead of opening.
        val remote = koinInject<com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase>()
        var featureOffToast by remember { mutableStateOf(false) }
        val guard: (String, () -> Unit) -> Unit = { flag, open -> if (remote.isOn(flag)) open() else featureOffToast = true }
        if (featureOffToast) {
            LaunchedEffect(Unit) { delay(2_500); featureOffToast = false }
            androidx.compose.ui.window.Popup(alignment = androidx.compose.ui.Alignment.BottomCenter, offset = androidx.compose.ui.unit.IntOffset(0, -220)) {
                com.billsplitter.app.core.ui.ToastPill(com.billsplitter.app.core.i18n.tr("الميزة دي متوقفة مؤقتاً", "This feature is paused for now"))
            }
        }

        val koin = org.koin.compose.getKoin()
        val homeWidgets = remember { koin.getOrNull<com.billsplitter.app.feature.household.domain.HomeWidgets>() }
        // Back from the background → re-read the remote config (throttled in the VM).
        androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
            updateVm.onIntent(com.billsplitter.app.feature.update.presentation.UpdateIntent.Resumed)
            onPauseOrDispose { homeWidgets?.sync() } // the widgets follow what was just changed
        }
        when (val r = update.requirement) {
            is com.billsplitter.app.feature.update.domain.model.UpdateRequirement.Maintenance -> {
                com.billsplitter.app.feature.update.presentation.MaintenanceScreen(r.message) {
                    updateVm.onIntent(com.billsplitter.app.feature.update.presentation.UpdateIntent.Check)
                }
                return@AppTheme
            }
            is com.billsplitter.app.feature.update.domain.model.UpdateRequirement.Required -> {
                com.billsplitter.app.feature.update.presentation.ForceUpdateScreen(r.message, koinInject<com.billsplitter.app.core.app.AppInfo>().versionName) {
                    updateVm.onIntent(com.billsplitter.app.feature.update.presentation.UpdateIntent.UpdateClicked)
                }
                return@AppTheme
            }
            is com.billsplitter.app.feature.update.domain.model.UpdateRequirement.Optional -> if (!update.optionalDismissed) {
                com.billsplitter.app.feature.update.presentation.UpdateAvailableDialog(
                    r.message,
                    onUpdate = { updateVm.onIntent(com.billsplitter.app.feature.update.presentation.UpdateIntent.UpdateClicked) },
                    onLater = { updateVm.onIntent(com.billsplitter.app.feature.update.presentation.UpdateIntent.LaterClicked) },
                )
            }
            com.billsplitter.app.feature.update.domain.model.UpdateRequirement.None -> Unit
        }

        val navigator = koinInject<AppNavigator>()
        val stack by navigator.stack.collectAsStateWithLifecycle()
        PlatformBackHandler(enabled = stack.size > 1) { navigator.back() }

        val badge by koinViewModel<AccountBadgeViewModel>().badge.collectAsStateWithLifecycle()
        // An invite link opened the app (or arrived while signed out): jump to the join screen once.
        val pendingInvite = koinInject<PendingInvite>()
        val groupScan = koinInject<GroupScanSession>()
        val recapSession = koinInject<com.billsplitter.app.feature.recap.domain.RecapSession>()
        val authUser = koinInject<ObserveAuthUserUseCase>()
        val resetBill = koinInject<ResetBillUseCase>()
        // A different account must never see the previous one's in-progress bill.
        LaunchedEffect(Unit) {
            authUser().map { it?.id }.distinctUntilChanged().drop(1).collect {
                resetBill(); groupScan.active.value = false; groupScan.scannedAmount.value = null
                groupScan.splitByItems.value = false; groupScan.itemSplit.value = null
            }
        }
        val billRepo = koinInject<BillRepository>()
        val calculateShares = koinInject<CalculateSharesUseCase>()
        val prepareItemDraft = koinInject<com.billsplitter.app.feature.groups.domain.usecase.PrepareItemDraftUseCase>()
        val buildItemSplit = koinInject<com.billsplitter.app.feature.groups.domain.usecase.BuildItemSplitUseCase>()
        // Push tap → open that group (after the splash; ignored when signed out).
        val pendingGroup = koinInject<com.billsplitter.app.core.deeplink.PendingGroupOpen>()
        val openGroupUseCase = koinInject<com.billsplitter.app.feature.groups.domain.usecase.OpenGroupUseCase>()
        val pushGroupId by pendingGroup.groupId.collectAsStateWithLifecycle()
        LaunchedEffect(pushGroupId) {
            val id = pushGroupId ?: return@LaunchedEffect
            pendingGroup.consume()
            openGroupUseCase(id)
            navigator.navigate(Route.GroupDetail)
        }
        // «بيتنا» push tap → that tab of the group.
        val pushHome by pendingGroup.home.collectAsStateWithLifecycle()
        LaunchedEffect(pushHome) {
            val (id, key) = pushHome ?: return@LaunchedEffect
            pendingGroup.consumeHome(); openGroupUseCase(id)
            val shop = key == com.billsplitter.app.core.deeplink.PendingGroupOpen.HOME_SHOP
            val target = if (shop) Route.HomeShopping else Route.HomeBills
            if (!remote.isOn(if (shop) com.billsplitter.app.feature.update.domain.model.Flags.HOME_SHOPPING else com.billsplitter.app.feature.update.domain.model.Flags.HOME_BILLS)) navigator.navigate(Route.GroupDetail)
            else if (navigator.current == Route.HomeShopping || navigator.current == Route.HomeBills || navigator.current == Route.GroupDetail) navigator.replace(target) else navigator.navigate(target)
        }
        // Announcement push tap → the screen the campaign points at.
        val pushRoute by pendingGroup.route.collectAsStateWithLifecycle()
        LaunchedEffect(pushRoute) {
            val r = pushRoute ?: return@LaunchedEffect
            pendingGroup.consumeRoute()
            routeForKey(r)?.let { navigator.openTab(it) }
        }
        val pendingCode by pendingInvite.code.collectAsStateWithLifecycle()
        LaunchedEffect(pendingCode) {
            if (pendingCode != null && navigator.current != Route.JoinGroup && navigator.current != Route.Auth) navigator.navigate(Route.JoinGroup)
        }

        // Profile link / QR (billsplitter://u/name) → that person's profile.
        val pendingProfile by pendingInvite.profile.collectAsStateWithLifecycle()
        LaunchedEffect(pendingProfile) {
            if (pendingProfile != null && navigator.current != Route.PublicProfile && navigator.current != Route.Auth) {
                if (remote.isOn(com.billsplitter.app.feature.update.domain.model.Flags.PROFILES)) navigator.navigate(Route.PublicProfile) else { pendingInvite.consumeProfile(); featureOffToast = true }
            }
        }

        // "New" / "Beta" labels follow the dashboard as soon as a fresh config arrives.
        val remoteConfig by remote().collectAsStateWithLifecycle()
        val featureTag: (String) -> String? = remember(remoteConfig) {
            { flag ->
                when (remote.label(flag)) {
                    com.billsplitter.app.feature.update.domain.model.FeatureLabelKind.New -> com.billsplitter.app.core.i18n.tr("جديد", "New")
                    com.billsplitter.app.feature.update.domain.model.FeatureLabelKind.Beta -> com.billsplitter.app.core.i18n.tr("تجريبي", "Beta")
                    null -> null
                }
            }
        }

        val openSettings = { navigator.openTab(Route.Settings) }
        val openTab: (AppTab) -> Unit = { tab ->
            val target = when (tab) { AppTab.Home -> Route.Home; AppTab.Groups -> Route.Groups; AppTab.History -> Route.History; AppTab.Settings -> Route.Settings }
            navigator.openTab(target)
        }
        // The three tabs of a home group swap in place, so back always leaves the group.
        val openHomeTab: (com.billsplitter.app.feature.household.presentation.HomeTab) -> Unit = { tab ->
            when (tab) {
                com.billsplitter.app.feature.household.presentation.HomeTab.Expenses -> navigator.replace(Route.GroupDetail)
                com.billsplitter.app.feature.household.presentation.HomeTab.Shopping -> guard(com.billsplitter.app.feature.update.domain.model.Flags.HOME_SHOPPING) { navigator.replace(Route.HomeShopping) }
                com.billsplitter.app.feature.household.presentation.HomeTab.Bills -> guard(com.billsplitter.app.feature.update.domain.model.Flags.HOME_BILLS) { navigator.replace(Route.HomeBills) }
            }
        }
        val startScan = { resetBill(); navigator.navigate(Route.Scan) }
        CompositionLocalProvider(com.billsplitter.app.core.ui.LocalFeatureTag provides featureTag, LocalAccountBadge provides badge, LocalSettingsAction provides openSettings, LocalTabAction provides openTab, com.billsplitter.app.core.ui.LocalScanAction provides startScan) {
            // Screen transitions: push = new screen slides in from the leading side (RTL-aware via layout direction)
            // with a fade; back = reverse; tab switches / resets = cross-fade.
            val sideSign = if (androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl) -1 else 1
            androidx.compose.animation.AnimatedContent(
                targetState = stack.last() to stack.size,
                transitionSpec = {
                    val from = initialState.second; val to = targetState.second
                    val dir = sideSign * when { to > from -> 1; to < from -> -1; else -> 0 }
                    if (dir == 0) {
                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))
                    } else {
                        (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(300)) { w -> dir * w / 4 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(300))) togetherWith
                            (androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(300)) { w -> -dir * w / 6 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200)))
                    }
                },
                label = "nav",
            ) { (route, _) ->
            when (route) {
                Route.Onboarding -> OnboardingScreen(
                    onStart = { navigator.resetTo(Route.Home) },
                    onSignIn = { navigator.resetTo(Route.Home); navigator.navigate(Route.Auth) },
                )
                Route.History -> HistoryScreen(onNavigateToReceiptStudio = { guard(com.billsplitter.app.feature.update.domain.model.Flags.RECEIPT_STUDIO) { navigator.navigate(Route.ReceiptStudio) } })
                Route.Home -> HomeScreen(
                    onNavigateToScan = { navigator.navigate(Route.Scan) },
                    onNavigateToSettings = { navigator.openTab(Route.Settings) },
                    onNavigateToGroups = { navigator.openTab(Route.Groups) },
                    onNavigateToSettle = { navigator.navigate(Route.SettleAll) },
                    onNavigateToGroup = { navigator.navigate(Route.GroupDetail) },
                    onNavigateToNotifications = { navigator.navigate(Route.Notifications) },
                    onNavigateToHomeTab = { tab ->
                        if (tab == com.billsplitter.app.feature.household.presentation.HomeTab.Bills) guard(com.billsplitter.app.feature.update.domain.model.Flags.HOME_BILLS) { navigator.navigate(Route.HomeBills) } else guard(com.billsplitter.app.feature.update.domain.model.Flags.HOME_SHOPPING) { navigator.navigate(Route.HomeShopping) }
                    },
                    onNavigateToRecap = { guard(recapSession.period.value?.flag ?: com.billsplitter.app.feature.update.domain.model.Flags.RECAP_YEAR) { navigator.navigate(Route.Recap) } },
                )
                Route.Notifications -> com.billsplitter.app.feature.notifications.presentation.NotificationsScreen(onNavigateBack = navigator::back, onNavigateToGroup = { navigator.navigate(Route.GroupDetail) }, onNavigateToRoute = { k ->
                    routeForKey(k)?.let { if (it == Route.SettleAll) navigator.navigate(it) else navigator.openTab(it) }
                })
                Route.SettleAll -> com.billsplitter.app.feature.settle.presentation.SettleScreen(onNavigateBack = navigator::back)
                Route.Scan -> ScanScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToPeople = {
                        if (groupScan.active.value && groupScan.splitByItems.value) {
                            // Group expense by items: the group's members become the people, then the normal assignment screen runs.
                            // Choices already made survive a trip back to the items (a new scan clears them itself).
                            billRepo.update { prepareItemDraft(it, groupScan.members.value) }
                            navigator.navigate(Route.Assign)
                        } else if (groupScan.active.value) {
                            // Group expense: take the scanned total (service + VAT) back to the form instead of splitting per item.
                            groupScan.scannedAmount.value = calculateShares.totals(billRepo.bill.value).total.toInputText()
                            navigator.back()
                        } else navigator.navigate(Route.People)
                    },
                    onNavigateToSettings = { navigator.openTab(Route.Settings) },
                    onNavigateToAuth = { navigator.navigate(Route.Auth) },
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                )
                Route.People -> PeopleScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToAssign = { navigator.navigate(Route.Assign) },
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                )
                Route.Assign -> AssignScreen(
                    // Fixed for this visit: the form clears the session while this screen is still sliding out.
                    groupMode = remember { groupScan.active.value && groupScan.splitByItems.value },
                    onNavigateBack = navigator::back,
                    onNavigateToSummary = {
                        if (groupScan.active.value && groupScan.splitByItems.value) {
                            // Back to the expense form (with or without the scanner in between); it reads the per-member amounts.
                            groupScan.itemSplit.value = buildItemSplit(billRepo.bill.value)
                            navigator.backTo(Route.AddExpense)
                        } else navigator.navigate(Route.Summary)
                    },
                )
                Route.Summary -> SummaryScreen(
                    onNavigateBack = navigator::back,
                    onNewBill = { navigator.resetTo(Route.Home) },
                    onNavigateToReceiptStudio = { guard(com.billsplitter.app.feature.update.domain.model.Flags.RECEIPT_STUDIO) { navigator.navigate(Route.ReceiptStudio) } },
                )
                Route.Settings -> SettingsScreen(
                    onNavigateToProfile = { guard(com.billsplitter.app.feature.update.domain.model.Flags.PROFILES) { navigator.navigate(Route.Profile) } },
                    onNavigateBack = navigator::back,
                    onNavigateToAuth = { navigator.navigate(Route.Auth) },
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                    homeEnabled = remote.isOn(com.billsplitter.app.feature.update.domain.model.Flags.HOME_SHOPPING) || remote.isOn(com.billsplitter.app.feature.update.domain.model.Flags.HOME_BILLS),
                    onNavigateToHome = { navigator.navigate(Route.HomeSettings) },
                    onNavigateToMemories = { guard(com.billsplitter.app.feature.update.domain.model.Flags.MEMORIES) { navigator.navigate(Route.Memories) } },
                )
                Route.Auth -> AuthScreen(onDone = navigator::back, onNavigateBack = navigator::back)
                Route.Groups -> GroupsScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToGroup = { navigator.navigate(Route.GroupDetail) },
                    onNavigateToJoin = { navigator.navigate(Route.JoinGroup) },
                    onNavigateToAuth = { navigator.navigate(Route.Auth) },
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                )
                Route.GroupDetail -> GroupDetailScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToAddExpense = { navigator.navigate(Route.AddExpense) },
                    homeTabs = { com.billsplitter.app.feature.household.presentation.HomeTabsHost(openHomeTab) },
                    summaryEnabled = remote.isOn(com.billsplitter.app.feature.update.domain.model.Flags.GROUP_SUMMARY),
                    onNavigateToSummary = { guard(com.billsplitter.app.feature.update.domain.model.Flags.GROUP_SUMMARY) { navigator.navigate(Route.GroupSummary) } },
                    onNavigateToSettle = { pendingGroup.focusSettle(it); navigator.navigate(Route.SettleAll) },
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                    onNavigateToReceiptStudio = { guard(com.billsplitter.app.feature.update.domain.model.Flags.RECEIPT_STUDIO) { navigator.navigate(Route.ReceiptStudio) } },
                    onNavigateToProfile = { u -> guard(com.billsplitter.app.feature.update.domain.model.Flags.PROFILES) { pendingInvite.openProfile(u) } },
                )
                Route.HomeSettings -> com.billsplitter.app.feature.household.presentation.settings.HomeSettingsScreen(onNavigateBack = navigator::back)
                Route.HomeShopping -> com.billsplitter.app.feature.household.presentation.shopping.ShoppingScreen(onNavigateBack = navigator::back, onSelectTab = openHomeTab)
                Route.HomeBills -> com.billsplitter.app.feature.household.presentation.bills.HomeBillsScreen(onNavigateBack = navigator::back, onSelectTab = openHomeTab)
                Route.AddExpense -> AddExpenseScreen(onNavigateBack = navigator::back, onNavigateToScan = { navigator.navigate(Route.Scan) }, onNavigateToAssign = { navigator.navigate(Route.Assign) })
                Route.JoinGroup -> JoinGroupScreen(
                    onNavigateBack = navigator::back,
                    // Replace the join screen with the group: back from the group lands on the groups list / home.
                    onNavigateToGroup = { navigator.replace(Route.GroupDetail) },
                    onNavigateToAuth = { navigator.navigate(Route.Auth) },
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                )
                Route.Pro -> com.billsplitter.app.feature.pro.presentation.ProScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToAuth = { navigator.navigate(Route.Auth) },
                )
                Route.ReceiptStudio -> com.billsplitter.app.feature.receipt.presentation.ReceiptStudioScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                    onNavigateToMemories = { guard(com.billsplitter.app.feature.update.domain.model.Flags.MEMORIES) { navigator.navigate(Route.Memories) } },
                )
                Route.Profile -> com.billsplitter.app.feature.profile.presentation.ProfileScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToEdit = { navigator.navigate(Route.ProfileEdit) },
                    onNavigateToAnalysis = { guard(com.billsplitter.app.feature.update.domain.model.Flags.ANALYSIS) { navigator.navigate(Route.Analysis) } },
                    onNavigateToPublicProfile = { u -> guard(com.billsplitter.app.feature.update.domain.model.Flags.PROFILES) { pendingInvite.openProfile(u) } },
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                )
                Route.ProfileEdit -> com.billsplitter.app.feature.profile.presentation.ProfileEditScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                )
                Route.PublicProfile -> com.billsplitter.app.feature.profile.presentation.PublicProfileScreen(
                    username = pendingProfile.orEmpty(),
                    onNavigateBack = { pendingInvite.consumeProfile(); navigator.back() },
                    onNavigateToGroup = { pendingInvite.consumeProfile(); navigator.replace(Route.GroupDetail) },
                    onNavigateToMyProfile = { pendingInvite.consumeProfile(); navigator.replace(Route.Profile) },
                )
                Route.GroupSummary -> com.billsplitter.app.feature.groupsummary.presentation.GroupSummaryScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToMember = { navigator.navigate(Route.MemberSummary) },
                )
                Route.MemberSummary -> com.billsplitter.app.feature.groupsummary.presentation.MemberSummaryScreen(onNavigateBack = navigator::back)
                Route.Analysis -> com.billsplitter.app.feature.analysis.presentation.AnalysisScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                )
                Route.Recap -> com.billsplitter.app.feature.recap.presentation.RecapScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                )
                Route.Memories -> com.billsplitter.app.feature.receipt.presentation.MemoriesScreen(
                    onNavigateBack = navigator::back,
                    onNavigateToPro = { navigator.navigate(Route.Pro) },
                )
            }
            }
        }
    }
}

/** campaigns.route → screen. Unknown / blank → null (stay where you are). "pro" exists only on the Pro build. */
internal fun routeForKey(key: String): Route? = when (key) {
    "home" -> Route.Home
    "scan" -> Route.Scan
    "groups" -> Route.Groups
    "history" -> Route.History
    "settings" -> Route.Settings
    com.billsplitter.app.core.deeplink.PendingGroupOpen.SETTLE -> Route.SettleAll
    else -> Route.entries.firstOrNull { it.name.equals(key, ignoreCase = true) }
}
