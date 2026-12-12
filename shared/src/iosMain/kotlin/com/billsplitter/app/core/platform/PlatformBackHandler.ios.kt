/**
 * PlatformBackHandler.ios
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // iOS has no system back button. Screens expose an on-screen back arrow (StepScaffold.onBack).
}
