/**
 * AppModules
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.di

import com.billsplitter.app.feature.update.presentation.UpdateViewModel
import com.billsplitter.app.core.app.AppInfo
import com.billsplitter.app.feature.pro.presentation.ProViewModel
import com.billsplitter.app.feature.receipt.presentation.MemoriesViewModel
import com.billsplitter.app.feature.recap.presentation.RecapViewModel
import com.billsplitter.app.feature.analysis.presentation.AnalysisViewModel
import com.billsplitter.app.feature.groupsummary.presentation.GroupSummaryViewModel
import com.billsplitter.app.feature.groupsummary.presentation.MemberSummaryViewModel
import com.billsplitter.app.feature.receipt.presentation.ReceiptStudioViewModel
import com.billsplitter.app.core.navigation.AppNavigator
import com.billsplitter.app.core.network.createHttpClient
import com.billsplitter.app.feature.assign.presentation.AssignViewModel
import com.billsplitter.app.feature.bill.data.BillRepositoryImpl
import com.billsplitter.app.feature.bill.domain.repository.BillRepository
import com.billsplitter.app.feature.bill.domain.usecase.AddItemUseCase
import com.billsplitter.app.feature.bill.domain.usecase.EnableManualEntryUseCase
import com.billsplitter.app.feature.settings.presentation.AccountBadgeViewModel
import com.billsplitter.app.feature.bill.domain.usecase.AddPersonUseCase
import com.billsplitter.app.feature.bill.domain.usecase.AssignAllToEveryoneUseCase
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ObserveBillUseCase
import com.billsplitter.app.feature.bill.domain.usecase.RemoveItemUseCase
import com.billsplitter.app.feature.bill.domain.usecase.RemovePersonUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ReplaceItemsUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ResetBillUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ToggleAssignmentUseCase
import com.billsplitter.app.feature.bill.domain.usecase.UpdateItemUseCase
import com.billsplitter.app.feature.bill.domain.usecase.UpdateRatesUseCase
import com.billsplitter.app.feature.home.presentation.HomeViewModel
import com.billsplitter.app.feature.people.presentation.PeopleViewModel
import com.billsplitter.app.feature.scan.data.repository.ReceiptScanRepositoryImpl
import com.billsplitter.app.core.backend.BackendConfig
import com.billsplitter.app.core.backend.SessionStore
import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.core.deeplink.PendingInvite
import com.billsplitter.app.feature.auth.data.AuthRepositoryImpl
import com.billsplitter.app.feature.auth.domain.repository.AuthRepository
import com.billsplitter.app.feature.auth.domain.usecase.DeleteAccountUseCase
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.auth.domain.usecase.SignInUseCase
import com.billsplitter.app.feature.auth.domain.usecase.SignOutUseCase
import com.billsplitter.app.feature.auth.domain.usecase.SignUpUseCase
import com.billsplitter.app.feature.auth.presentation.AuthViewModel
import com.billsplitter.app.feature.groups.data.GroupsRepositoryImpl
import com.billsplitter.app.feature.notifications.presentation.NotificationsViewModel
import com.billsplitter.app.feature.settle.presentation.SettleViewModel
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository
import com.billsplitter.app.feature.groups.domain.usecase.AddExpenseUseCase
import com.billsplitter.app.feature.groups.domain.usecase.AddGhostMemberUseCase
import com.billsplitter.app.feature.groups.domain.usecase.CreateGroupUseCase
import com.billsplitter.app.feature.groups.domain.usecase.CreateInviteUseCase
import com.billsplitter.app.feature.groups.domain.usecase.DeleteExpenseUseCase
import com.billsplitter.app.feature.groups.domain.usecase.GetGroupDetailUseCase
import com.billsplitter.app.feature.groups.domain.usecase.JoinGroupUseCase
import com.billsplitter.app.feature.groups.domain.usecase.LeaveGroupUseCase
import com.billsplitter.app.feature.groups.domain.usecase.ListGroupsUseCase
import com.billsplitter.app.feature.groups.domain.usecase.ObserveActiveGroupIdUseCase
import com.billsplitter.app.feature.groups.domain.usecase.OpenGroupUseCase
import com.billsplitter.app.feature.groups.domain.usecase.PreviewInviteUseCase
import com.billsplitter.app.feature.groups.domain.usecase.RecordSettlementUseCase
import com.billsplitter.app.feature.groups.domain.usecase.RemoveMemberUseCase
import com.billsplitter.app.feature.groups.domain.usecase.RevokeInvitesUseCase
import com.billsplitter.app.feature.groups.domain.usecase.GetMyInstapayAddressUseCase
import com.billsplitter.app.feature.groups.domain.usecase.SetGroupDueDateUseCase
import com.billsplitter.app.feature.groups.domain.usecase.SetInstapayAddressUseCase
import com.billsplitter.app.feature.groups.domain.usecase.SplitEquallyUseCase
import com.billsplitter.app.feature.groups.domain.usecase.SuggestSettlementsUseCase
import com.billsplitter.app.feature.groups.presentation.AddExpenseViewModel
import com.billsplitter.app.feature.groups.presentation.GroupDetailViewModel
import com.billsplitter.app.feature.groups.presentation.GroupsViewModel
import com.billsplitter.app.feature.groups.presentation.JoinGroupViewModel
import com.billsplitter.app.feature.scan.data.repository.ScanQuotaRepositoryImpl
import com.billsplitter.app.feature.scan.domain.repository.ReceiptScanRepository
import com.billsplitter.app.feature.scan.domain.repository.ScanQuotaRepository
import com.billsplitter.app.feature.scan.domain.usecase.ObserveScanQuotaUseCase
import com.billsplitter.app.feature.scan.domain.usecase.RefreshScanQuotaUseCase
import com.billsplitter.app.feature.scan.domain.usecase.ScanReceiptUseCase
import com.billsplitter.app.feature.scan.presentation.ScanViewModel
import com.billsplitter.app.feature.settings.data.SettingsRepositoryImpl
import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository
import com.billsplitter.app.feature.settings.domain.usecase.AcceptAiConsentUseCase
import com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.billsplitter.app.feature.settings.domain.usecase.RevokeAiConsentUseCase
import com.billsplitter.app.feature.settings.presentation.SettingsViewModel
import com.billsplitter.app.feature.summary.presentation.SummaryViewModel
import com.billsplitter.app.feature.household.presentation.HomeTabsViewModel
import com.billsplitter.app.feature.household.presentation.shopping.ShoppingViewModel
import com.billsplitter.app.feature.household.presentation.bills.HomeBillsViewModel
import com.billsplitter.app.feature.household.presentation.settings.HomeSettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import com.billsplitter.app.feature.profile.presentation.ProfileViewModel
import com.billsplitter.app.feature.profile.presentation.PublicProfileViewModel
import com.billsplitter.app.feature.history.data.HistoryRepositoryImpl
import com.billsplitter.app.feature.history.domain.HistoryRepository
import com.billsplitter.app.feature.history.domain.usecase.ClearHistoryUseCase
import com.billsplitter.app.feature.history.domain.usecase.ObserveHistoryUseCase
import com.billsplitter.app.feature.history.domain.usecase.SaveBillToHistoryUseCase
import com.billsplitter.app.feature.history.presentation.HistoryViewModel
import com.billsplitter.app.feature.onboarding.data.OnboardingRepositoryImpl
import com.billsplitter.app.feature.onboarding.domain.CompleteOnboardingUseCase
import com.billsplitter.app.feature.onboarding.domain.IsOnboardingSeenUseCase
import com.billsplitter.app.feature.onboarding.domain.OnboardingRepository
import com.billsplitter.app.feature.onboarding.presentation.OnboardingViewModel
import org.koin.core.module.Module
import org.koin.core.KoinApplication
import org.koin.dsl.module

/** Implemented per platform: provides KeyValueStore (needs Android Context). */
expect val platformModule: Module

val coreModule = module {
    single { AppNavigator() }
    single { createHttpClient() }
    single { SessionStore(get(), get()) }
    single { SupabaseClient(get(), get(), get()) }
    single { com.billsplitter.app.core.deeplink.PendingGroupOpen() }
    // Push: Android overrides PushTokenSource with FCM at startup; iOS keeps NoPushTokenSource for now.
    single<com.billsplitter.app.core.push.PushTokenSource> { com.billsplitter.app.core.push.NoPushTokenSource }
    single { com.billsplitter.app.core.push.PushRegistrar(get(), get(), get(), kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)) }
    single { PendingInvite() }
}

val authModule = module {
    single<AuthRepository> { AuthRepositoryImpl(get(), get(), get()) }
    factory { ObserveAuthUserUseCase(get()) }
    factory { com.billsplitter.app.feature.auth.domain.usecase.HasSessionUseCase(get()) }
    factory { com.billsplitter.app.feature.auth.domain.usecase.EnsureGuestSessionUseCase(get()) }
    factory { SignInUseCase(get()) }
    factory { com.billsplitter.app.feature.auth.domain.usecase.SignInWithProviderUseCase(get()) }
    factory { SignUpUseCase(get()) }
    factory { SignOutUseCase(get(), get()) }
    factory { DeleteAccountUseCase(get(), get()) }
    viewModelOf(::AuthViewModel)
}

val groupsModule = module {
    single { com.billsplitter.app.feature.groups.domain.GroupScanSession() }
    single<GroupsRepository> { GroupsRepositoryImpl(get(), get()) }
    single<com.billsplitter.app.feature.offers.domain.repository.OffersRepository> { com.billsplitter.app.feature.offers.data.OffersRepositoryImpl(get(), get()) }
    factory { com.billsplitter.app.feature.offers.domain.usecase.GetUpcomingOffersUseCase(get()) }
    factory { com.billsplitter.app.feature.offers.domain.usecase.TrackOfferClickUseCase(get()) }
    single<com.billsplitter.app.feature.notifications.domain.repository.NotificationsRepository> { com.billsplitter.app.feature.notifications.data.NotificationsRepositoryImpl(get(), get()) }
    factory { com.billsplitter.app.feature.notifications.domain.usecase.GetNotificationsUseCase(get()) }
    factory { com.billsplitter.app.feature.notifications.domain.usecase.MarkNotificationsReadUseCase(get()) }
    factory { OpenGroupUseCase(get()) }
    factory { com.billsplitter.app.feature.groups.domain.usecase.GetGroupsOverviewUseCase(get(), get()) }
    single<com.billsplitter.app.feature.settle.domain.repository.SettleRepository> { com.billsplitter.app.feature.settle.data.SettleRepositoryImpl(get()) }
    factory { com.billsplitter.app.feature.settle.domain.usecase.BuildSettleLinesUseCase(get()) }
    factory { com.billsplitter.app.feature.settle.domain.usecase.GetSettleOverviewUseCase(get()) }
    factory { com.billsplitter.app.feature.settle.domain.usecase.ClaimPaymentUseCase(get()) }
    factory { com.billsplitter.app.feature.settle.domain.usecase.RespondClaimUseCase(get()) }
    factory { com.billsplitter.app.feature.settle.domain.usecase.CancelClaimUseCase(get()) }
    factory { com.billsplitter.app.feature.settle.domain.usecase.NudgeClaimUseCase(get()) }
    factory { com.billsplitter.app.feature.settle.domain.usecase.MarkReceivedUseCase(get()) }
    single<com.billsplitter.app.feature.groups.domain.repository.GroupsOverviewCache> { com.billsplitter.app.feature.groups.data.GroupsOverviewCacheImpl(get()) }
    factory { com.billsplitter.app.feature.groups.domain.usecase.SendRemindersUseCase(get()) }
    factory { ObserveActiveGroupIdUseCase(get()) }
    factory { ListGroupsUseCase(get()) }
    factory { SetGroupDueDateUseCase(get()) }
    factory { SetInstapayAddressUseCase(get()) }
    factory { GetMyInstapayAddressUseCase(get()) }
    factory { GetGroupDetailUseCase(get()) }
    factory { CreateGroupUseCase(get()) }
    factory { AddGhostMemberUseCase(get()) }
    factory { CreateInviteUseCase(get()) }
    factory { RevokeInvitesUseCase(get()) }
    factory { PreviewInviteUseCase(get()) }
    factory { JoinGroupUseCase(get()) }
    factory { LeaveGroupUseCase(get()) }
    factory { RemoveMemberUseCase(get()) }
    factory { DeleteExpenseUseCase(get()) }
    factory { RecordSettlementUseCase(get()) }
    factory { SplitEquallyUseCase() }
    factory { SuggestSettlementsUseCase() }
    factory { AddExpenseUseCase(get(), get()) }
    factory { com.billsplitter.app.feature.groups.domain.usecase.MembersToBillPeopleUseCase() }
    factory { com.billsplitter.app.feature.groups.domain.usecase.BuildItemSplitUseCase(get()) }
    factory { com.billsplitter.app.feature.groups.domain.usecase.BuildExpensePartsUseCase(get()) }
    viewModelOf(::GroupsViewModel)
    viewModelOf(::GroupDetailViewModel)
    factory { com.billsplitter.app.feature.groups.domain.usecase.PrepareItemDraftUseCase(get()) }
    factory { com.billsplitter.app.feature.groups.domain.usecase.ItemNamesByMemberUseCase() }
    viewModelOf(::AddExpenseViewModel)
    viewModelOf(::JoinGroupViewModel)
}

val billModule = module {
    single<BillRepository> { BillRepositoryImpl() }
    factory { ObserveBillUseCase(get()) }
    factory { ResetBillUseCase(get()) }
    factory { ReplaceItemsUseCase(get()) }
    factory { AddItemUseCase(get()) }
    factory { EnableManualEntryUseCase(get()) }
    factory { UpdateItemUseCase(get()) }
    factory { RemoveItemUseCase(get()) }
    factory { UpdateRatesUseCase(get()) }
    factory { com.billsplitter.app.feature.bill.domain.usecase.ApplyDetectedAdjustmentsUseCase(get()) }
    factory { com.billsplitter.app.feature.bill.domain.usecase.UpdateAdjustmentUseCase(get()) }
    factory { AddPersonUseCase(get()) }
    factory { RemovePersonUseCase(get()) }
    factory { com.billsplitter.app.feature.bill.domain.usecase.MarkMeUseCase(get()) }
    factory { ToggleAssignmentUseCase(get()) }
    factory { com.billsplitter.app.feature.bill.domain.usecase.ToggleUnitAssignmentUseCase(get()) }
    factory { com.billsplitter.app.feature.bill.domain.usecase.ResetUnitsUseCase(get()) }
    factory { com.billsplitter.app.feature.bill.domain.usecase.ToggleSeededUnitUseCase(get()) }
    factory { com.billsplitter.app.feature.bill.domain.usecase.MergeUnitsUseCase(get()) }
    factory { com.billsplitter.app.feature.bill.domain.usecase.ToggleEveryoneUseCase(get()) }
    factory { com.billsplitter.app.feature.bill.domain.usecase.RestoreBillUseCase(get()) }
    factory { AssignAllToEveryoneUseCase(get()) }
    factory { CalculateSharesUseCase() }
}

val settingsModule = module {
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
    factory { ObserveSettingsUseCase(get()) }
    factory { RevokeAiConsentUseCase(get()) }
    factory { com.billsplitter.app.feature.settings.domain.usecase.SetThemeUseCase(get()) }
    factory { com.billsplitter.app.feature.settings.domain.usecase.SetLanguageUseCase(get()) }
    factory { AcceptAiConsentUseCase(get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::AccountBadgeViewModel)
}

val scanModule = module {
    single { com.billsplitter.app.core.platform.DeviceId(get(), get()) }
    single<ScanQuotaRepository> { ScanQuotaRepositoryImpl(get(), get()) }
    single<ReceiptScanRepository> { ReceiptScanRepositoryImpl(client = get(), quotaRepository = get(), deviceId = get(), integrity = get()) }
    factory { ObserveScanQuotaUseCase(get()) }
    factory { RefreshScanQuotaUseCase(get()) }
    factory { ScanReceiptUseCase(get()) }
    viewModelOf(::ScanViewModel)
}

val onboardingModule = module {
    single<OnboardingRepository> { OnboardingRepositoryImpl(get()) }
    factory { IsOnboardingSeenUseCase(get()) }
    factory { CompleteOnboardingUseCase(get()) }
    viewModelOf(::OnboardingViewModel)
}

val historyModule = module {
    single<HistoryRepository> { HistoryRepositoryImpl(get(), get<AuthRepository>().user, get()) }
    factory { ObserveHistoryUseCase(get()) }
    factory { ClearHistoryUseCase(get()) }
    factory { com.billsplitter.app.feature.history.domain.usecase.DeleteHistoryEntryUseCase(get()) }
    factory { SaveBillToHistoryUseCase(get(), get()) }
    viewModelOf(::HistoryViewModel)
}

val presentationModule = module {
    viewModelOf(::HomeViewModel)
    viewModelOf(::SettleViewModel)
    viewModelOf(::NotificationsViewModel)
    viewModelOf(::PeopleViewModel)
    viewModelOf(::AssignViewModel)
    viewModelOf(::SummaryViewModel)
}

/** Pro (subscription, saved names). Billing itself = PlatformBilling in platformModule. */
val proModule = module {
    single<com.billsplitter.app.feature.pro.domain.repository.ProRepository> { com.billsplitter.app.feature.pro.data.ProRepositoryImpl(get(), get(), get()) }
    factory { com.billsplitter.app.feature.pro.domain.usecase.ObserveProStateUseCase(get()) }
    factory { com.billsplitter.app.feature.pro.domain.usecase.RefreshProUseCase(get()) }
    factory { com.billsplitter.app.feature.pro.domain.usecase.EnsureProUseCase(get()) }
    factory { com.billsplitter.app.feature.pro.domain.usecase.LoadProProductUseCase(get()) }
    factory { com.billsplitter.app.feature.pro.domain.usecase.ManageSubscriptionUrlUseCase(get()) }
    factory { com.billsplitter.app.feature.pro.domain.usecase.PurchaseProUseCase(get(), get(), get()) }
    factory { com.billsplitter.app.feature.pro.domain.usecase.RestorePurchasesUseCase(get(), get()) }
    single<com.billsplitter.app.feature.pro.domain.repository.SavedPeopleRepository> { com.billsplitter.app.feature.pro.data.SavedPeopleRepositoryImpl(get()) }
    factory { com.billsplitter.app.feature.pro.domain.usecase.ListSavedPeopleUseCase(get()) }
    factory { com.billsplitter.app.feature.pro.domain.usecase.SaveSavedPersonUseCase(get()) }
    factory { com.billsplitter.app.feature.pro.domain.usecase.DeleteSavedPersonUseCase(get()) }
    viewModelOf(::ProViewModel)
    // Profile
    single<com.billsplitter.app.feature.profile.domain.repository.ProfileRepository> { com.billsplitter.app.feature.profile.data.ProfileRepositoryImpl(get(), get()) }
    factory { com.billsplitter.app.feature.profile.domain.usecase.GetMyProfileUseCase(get()) }
    factory { com.billsplitter.app.feature.profile.domain.usecase.GetPublicProfileUseCase(get()) }
    factory { com.billsplitter.app.feature.profile.domain.usecase.CheckUsernameUseCase(get()) }
    factory { com.billsplitter.app.feature.profile.domain.usecase.UpdateProfileUseCase(get()) }
    factory { com.billsplitter.app.feature.profile.domain.usecase.SetAvatarUseCase(get()) }
    factory { com.billsplitter.app.feature.profile.domain.usecase.SetInstapayUseCase(get()) }
    factory { com.billsplitter.app.feature.profile.domain.usecase.ReportProfileUseCase(get()) }
    factory { com.billsplitter.app.feature.profile.domain.usecase.BlockProfileUseCase(get()) }
    viewModelOf(::ProfileViewModel)
    viewModelOf(::PublicProfileViewModel)
}

/** Receipt Studio + Memories (themed share images; Pro styles). */
val receiptModule = module {
    factory { com.billsplitter.app.feature.receipt.domain.usecase.BuildReceiptTextUseCase() }
    single { com.billsplitter.app.feature.receipt.domain.ReceiptSource() }
    single<com.billsplitter.app.feature.receipt.domain.repository.CustomThemesRepository> { com.billsplitter.app.feature.receipt.data.CustomThemesRepositoryImpl(get()) }
    factory { com.billsplitter.app.feature.receipt.domain.usecase.ListCustomThemesUseCase(get()) }
    factory { com.billsplitter.app.feature.receipt.domain.usecase.SaveCustomThemeUseCase(get()) }
    factory { com.billsplitter.app.feature.receipt.domain.usecase.DeleteCustomThemeUseCase(get()) }
    single<com.billsplitter.app.feature.receipt.domain.repository.MemoriesRepository> { com.billsplitter.app.feature.receipt.data.MemoriesRepositoryImpl(get()) }
    factory { com.billsplitter.app.feature.receipt.domain.usecase.ListMemoriesUseCase(get()) }
    factory { com.billsplitter.app.feature.receipt.domain.usecase.SaveMemoryUseCase(get()) }
    factory { com.billsplitter.app.feature.receipt.domain.usecase.DeleteMemoryUseCase(get()) }
    viewModelOf(::MemoriesViewModel)
    viewModelOf(::ReceiptStudioViewModel)
}

/** «ملخص الجروب» + «تحليلك». */
val insightsModule = module {
    single { com.billsplitter.app.feature.groupsummary.domain.GroupSummarySession() }
    single<com.billsplitter.app.feature.groupsummary.domain.repository.GroupSummaryRepository> { com.billsplitter.app.feature.groupsummary.data.GroupSummaryRepositoryImpl(get()) }
    factory { com.billsplitter.app.feature.groupsummary.domain.usecase.GetGroupSummaryUseCase(get()) }
    factory { com.billsplitter.app.feature.groupsummary.domain.usecase.GetMemberSummaryUseCase(get()) }
    factory { com.billsplitter.app.feature.groupsummary.domain.usecase.NextPayerUseCase() }
    viewModelOf(::GroupSummaryViewModel)
    viewModelOf(::MemberSummaryViewModel)
    single<com.billsplitter.app.feature.analysis.domain.repository.AnalysisRepository> { com.billsplitter.app.feature.analysis.data.AnalysisRepositoryImpl(get()) }
    factory { com.billsplitter.app.feature.analysis.domain.usecase.GetAnalysisUseCase(get()) }
    factory { com.billsplitter.app.feature.analysis.domain.usecase.ForecastUseCase() }
    factory { com.billsplitter.app.feature.analysis.domain.usecase.ExplainSpendingUseCase() }
    viewModelOf(::AnalysisViewModel)
}

/** «بيتنا»: shared shopping list + home bills. */
val householdModule = module {
    single<com.billsplitter.app.feature.household.domain.repository.HomeCatalogRepository> { com.billsplitter.app.feature.household.data.HomeCatalogRepositoryImpl() }
    single<com.billsplitter.app.feature.household.domain.repository.ShoppingRepository> { com.billsplitter.app.feature.household.data.ShoppingRepositoryImpl(get()) }
    single<com.billsplitter.app.feature.household.domain.repository.HomeBillsRepository> { com.billsplitter.app.feature.household.data.HomeBillsRepositoryImpl(get()) }
    factory { com.billsplitter.app.feature.household.domain.usecase.ParseShoppingTextUseCase() }
    factory { com.billsplitter.app.feature.household.domain.usecase.SearchCatalogUseCase() }
    factory { com.billsplitter.app.feature.household.domain.usecase.UsualItemsUseCase() }
    factory { com.billsplitter.app.feature.household.domain.usecase.UnderstandItemsUseCase(get()) }
    single<com.billsplitter.app.feature.household.domain.repository.HomeWidgetStore> { com.billsplitter.app.feature.household.data.HomeWidgetStoreImpl(get()) }
    factory { com.billsplitter.app.feature.household.domain.usecase.HomeWidgetUseCase(get(), get(), get(), get()) }
    single { com.billsplitter.app.feature.household.domain.HomeSession() }
    viewModelOf(::HomeTabsViewModel)
    viewModelOf(::ShoppingViewModel)
    viewModelOf(::HomeBillsViewModel)
    viewModel { HomeSettingsViewModel(get(), get(), get(), getOrNull()) }
    factory { com.billsplitter.app.feature.household.domain.usecase.SuggestSwapsUseCase() }
    factory { com.billsplitter.app.feature.household.domain.usecase.HandleHomeActionUseCase(get(), get(), get()) }
}

/** «قسمتك»: yearly + monthly recap. */
val recapModule = module {
    single { com.billsplitter.app.feature.recap.domain.RecapSession() }
    single<com.billsplitter.app.feature.recap.domain.repository.RecapRepository> { com.billsplitter.app.feature.recap.data.RecapRepositoryImpl(get()) }
    factory { com.billsplitter.app.feature.recap.domain.usecase.GetRecapUseCase(get()) }
    factory { com.billsplitter.app.feature.recap.domain.usecase.GetRecapCardsUseCase(get()) }
    viewModelOf(::RecapViewModel)
}

/** Force / soft update (public app_config). */
val updateModule = module {
    single<com.billsplitter.app.feature.update.domain.repository.UpdateRepository> { com.billsplitter.app.feature.update.data.UpdateRepositoryImpl(get()) }

    factory { com.billsplitter.app.feature.update.domain.usecase.CheckForUpdateUseCase(get(), get()) }
    factory { com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase(get(), get()) { get<com.billsplitter.app.core.backend.SupabaseClient>().currentUserId } }
    single<com.billsplitter.app.feature.session.domain.repository.SessionRepository> { com.billsplitter.app.feature.session.data.SessionRepositoryImpl(get()) }
    factory { com.billsplitter.app.feature.session.domain.usecase.TrackSessionUseCase(get(), get(), get()) }
    viewModelOf(::UpdateViewModel)
}

val appModules = listOf(coreModule, platformModule, authModule, groupsModule, billModule, settingsModule, scanModule, onboardingModule, historyModule, presentationModule, proModule, receiptModule, recapModule, insightsModule, householdModule, updateModule)

/** Shared Koin setup used by both platforms (each calls startKoin { ...platform config...; installAppModules() }). */
fun KoinApplication.installAppModules(backend: BackendConfig, appInfo: AppInfo = AppInfo()) {
    modules(module { single { backend }; single { appInfo } })
    modules(appModules)
}
