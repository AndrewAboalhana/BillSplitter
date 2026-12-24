/**
 * PlatformModule.ios
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.di

import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.core.platform.PlatformApps
import com.billsplitter.app.core.platform.PlatformBilling
import com.billsplitter.app.core.platform.PlatformClipboard
import com.billsplitter.app.core.platform.PlatformShare
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single { KeyValueStore() }
    single<com.billsplitter.app.core.security.SecureStore> { com.billsplitter.app.core.security.IosSecureStore(get()) }
    single<com.billsplitter.app.core.security.AppIntegrity> { com.billsplitter.app.core.security.IosDeviceCheck }
    single { com.billsplitter.app.core.platform.LocalFiles() }
    single { com.billsplitter.app.core.platform.HardwareId() }
    single { PlatformShare() }
    single { PlatformClipboard() }
    single { PlatformApps() }
    single { PlatformBilling() }
    single<com.billsplitter.app.core.auth.AppleAuthCode> { com.billsplitter.app.core.auth.IosAppleAuthCode }
}
