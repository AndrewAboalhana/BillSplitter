/**
 * SpeechInput — the phone's own speech recognition: free, no audio leaves through us, and nothing is recorded by the app.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import androidx.compose.runtime.Composable

/** Opens the phone's "speak now" and hands the words to [onText]; null = this phone has none (the button is hidden). */
@Composable
expect fun rememberSpeechInput(arabic: Boolean, onText: (String) -> Unit): (() -> Unit)?
