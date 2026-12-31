/**
 * SpeechInput.ios — a small "I'm listening" card over Apple's speech recognition (SpeechBridge.swift). It ends by itself after two quiet seconds.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.PillStyle
import com.billsplitter.app.core.ui.breathing

/** Exactly one [onEnd] per start. [error]: "denied" | "nothing" | "unavailable". */
interface IosSpeechCallback {
    fun onPartial(text: String)
    fun onEnd(text: String, error: String?)
}
interface IosSpeechHandler {
    fun isAvailable(arabic: Boolean): Boolean
    fun start(arabic: Boolean, callback: IosSpeechCallback)
    fun stop()
    fun cancel()
}
/** Set from Swift at launch: IosSpeechBridge.shared.handler = SpeechBridge() */
object IosSpeechBridge { var handler: IosSpeechHandler? = null }

@Composable
actual fun rememberSpeechInput(arabic: Boolean, onText: (String) -> Unit): (() -> Unit)? {
    val handler = IosSpeechBridge.handler; val heard by rememberUpdatedState(onText)
    val available = remember(handler, arabic) { handler?.isAvailable(arabic) == true }
    var open by remember { mutableStateOf(false) }; var words by remember { mutableStateOf("") }; var problem by remember { mutableStateOf<String?>(null) }
    if (handler == null || !available) return null
    val start = {
        words = ""; problem = null; open = true
        handler.start(arabic, object : IosSpeechCallback {
            override fun onPartial(text: String) { words = text }
            override fun onEnd(text: String, error: String?) { if (error == null && text.isNotBlank()) { open = false; heard(text) } else problem = error ?: "nothing" }
        })
    }
    if (open) {
        DisposableEffect(Unit) { onDispose { handler.cancel() } }
        Dialog(onDismissRequest = { open = false }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppColors.Card).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box((if (problem == null) Modifier.breathing() else Modifier).size(76.dp).clip(CircleShape).background(if (problem == null) AppColors.Action else AppColors.Bg3), contentAlignment = Alignment.Center) { AppIconView(AppIcon.Mic, size = 32.dp, tint = if (problem == null) AppColors.OnAction else AppColors.Text2) }
                Text(
                    when (problem) {
                        null -> words.ifBlank { tr("سامعك، قول البيت محتاج إيه", "I'm listening. What does home need?") }
                        "denied" -> tr("افتح المايك والتعرّف على الكلام لـ Split من إعدادات الموبايل", "Allow Microphone and Speech Recognition for Split in the phone's Settings")
                        "nothing" -> tr("مسمعتش حاجة، جرّب تاني", "I didn't hear anything. Try again")
                        else -> tr("مش شغّال دلوقتي، جرّب تاني كمان شوية", "It isn't available right now. Try again in a bit")
                    },
                    style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 16.dp),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(tr("إلغاء", "Cancel"), { open = false }, Modifier.weight(1f), PillStyle.Ghost)
                    if (problem == null) PillButton(tr("تمام", "Done"), { handler.stop() }, Modifier.weight(1f)) else if (problem != "denied") PillButton(tr("جرّب تاني", "Try again"), start, Modifier.weight(1f))
                }
            }
        }
    }
    return start
}
