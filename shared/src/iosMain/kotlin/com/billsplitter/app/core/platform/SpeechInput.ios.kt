/**
 * SpeechInput.ios — none of our own yet (docs/IOS-PENDING.md): the iPhone keyboard already has a microphone key that types into the same field.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import androidx.compose.runtime.Composable

@Composable
actual fun rememberSpeechInput(arabic: Boolean, onText: (String) -> Unit): (() -> Unit)? = null
