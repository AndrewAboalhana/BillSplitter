/**
 * PlatformBackHandler
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import androidx.compose.runtime.Composable

/** System back. Android: BackHandler. iOS: no-op (swipe-back not wired; UI has a back button). */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
