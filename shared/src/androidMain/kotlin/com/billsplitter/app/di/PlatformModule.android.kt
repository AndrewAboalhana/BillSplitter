/**
 * PlatformModule.android
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.di

import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.core.platform.PlatformApps
import com.billsplitter.app.core.platform.PlatformBilling
import com.billsplitter.app.core.platform.PlatformClipboard
import com.billsplitter.app.core.platform.PlatformShare
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single { KeyValueStore(androidContext()) }
    single<com.billsplitter.app.core.security.SecureStore> { com.billsplitter.app.core.security.AndroidSecureStore(androidContext()) }
    single<com.billsplitter.app.core.security.AppIntegrity> { com.billsplitter.app.core.security.PlayIntegrity(androidContext(), get<com.billsplitter.app.core.backend.BackendConfig>().playCloudProject) }
    single { com.billsplitter.app.core.platform.LocalFiles(androidContext()) }
    single { com.billsplitter.app.core.platform.HardwareId(androidContext()) }
    single { PlatformShare(androidContext()) }
    single { PlatformClipboard(androidContext()) }
    single { PlatformApps(androidContext()) }
    single { PlatformBilling(androidContext()) }
    single<com.billsplitter.app.core.auth.AppleAuthCode> { com.billsplitter.app.core.auth.NoAppleAuthCode }
}
