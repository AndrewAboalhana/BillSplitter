package com.billsplitter.app.di

import com.billsplitter.app.core.navigation.AppNavigator
import com.billsplitter.app.core.network.createHttpClient
import com.billsplitter.app.feature.assign.presentation.AssignViewModel
import com.billsplitter.app.feature.bill.data.BillRepositoryImpl
import com.billsplitter.app.feature.bill.domain.repository.BillRepository
import com.billsplitter.app.feature.bill.domain.usecase.AddItemUseCase
import com.billsplitter.app.feature.bill.domain.usecase.EnableManualEntryUseCase
import com.billsplitter.app.feature.settings.presentation.ApiBadgeViewModel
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
import com.billsplitter.app.feature.scan.data.source.GeminiScanDataSource
import com.billsplitter.app.feature.scan.data.source.OpenAiScanDataSource
import com.billsplitter.app.feature.scan.domain.repository.ReceiptScanRepository
import com.billsplitter.app.feature.scan.domain.usecase.ScanReceiptUseCase
import com.billsplitter.app.feature.scan.presentation.ScanViewModel
import com.billsplitter.app.feature.settings.data.SettingsRepositoryImpl
import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository
import com.billsplitter.app.feature.settings.domain.usecase.AcceptAiConsentUseCase
import com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.billsplitter.app.feature.settings.domain.usecase.SaveSettingsUseCase
import com.billsplitter.app.feature.settings.presentation.SettingsViewModel
import com.billsplitter.app.feature.summary.presentation.SummaryViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.module.Module
import org.koin.core.KoinApplication
import org.koin.dsl.module

/** Implemented per platform: provides KeyValueStore (needs Android Context). */
expect val platformModule: Module

val coreModule = module {
    single { AppNavigator() }
    single { createHttpClient() }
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
    factory { AddPersonUseCase(get()) }
    factory { RemovePersonUseCase(get()) }
    factory { ToggleAssignmentUseCase(get()) }
    factory { AssignAllToEveryoneUseCase(get()) }
    factory { CalculateSharesUseCase() }
}

val settingsModule = module {
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
    factory { ObserveSettingsUseCase(get()) }
    factory { SaveSettingsUseCase(get()) }
    factory { AcceptAiConsentUseCase(get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::ApiBadgeViewModel)
}

val scanModule = module {
    single<ReceiptScanRepository> {
        ReceiptScanRepositoryImpl(
            settingsRepository = get(),
            gemini = GeminiScanDataSource(get()),
            openAi = OpenAiScanDataSource(get()),
        )
    }
    factory { ScanReceiptUseCase(get()) }
    viewModelOf(::ScanViewModel)
}

val presentationModule = module {
    viewModelOf(::HomeViewModel)
    viewModelOf(::PeopleViewModel)
    viewModelOf(::AssignViewModel)
    viewModelOf(::SummaryViewModel)
}

val appModules = listOf(coreModule, platformModule, billModule, settingsModule, scanModule, presentationModule)

/** Shared Koin setup used by both platforms (each calls startKoin { ...platform config...; installAppModules() }). */
fun KoinApplication.installAppModules() {
    modules(appModules)
}
