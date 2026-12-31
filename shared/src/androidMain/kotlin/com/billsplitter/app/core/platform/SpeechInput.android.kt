/**
 * SpeechInput.android — the system "speak now" screen (RecognizerIntent). It runs in the speech app, so Split needs no microphone permission.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberSpeechInput(arabic: Boolean, onText: (String) -> Unit): (() -> Unit)? {
    val context = LocalContext.current; val heard by rememberUpdatedState(onText)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { heard(it) }
    }
    val intent = remember(arabic) {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (arabic) "ar-EG" else "en-US")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, if (arabic) "نص كيلو جبنة رومي، كرتونة بيض…" else "Half a kilo of cheese, a tray of eggs…")
    }
    // Needs the matching <queries> entry in the manifest (Android 11+).
    val available = remember(intent) { intent.resolveActivity(context.packageManager) != null }
    return if (available) ({ runCatching { launcher.launch(intent) } }) else null
}
