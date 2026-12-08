/**
 * Feedback
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One-line red message under a form (validation / server failure). */
@Composable
fun InlineError(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.fillMaxWidth().clip(shape).background(AppColors.Red.copy(alpha = 0.08f))
            .border(BorderStroke(1.dp, AppColors.Red.copy(alpha = 0.25f)), shape).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text("⚠️  $text", style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Red, lineHeight = 20.sp), modifier = Modifier.fillMaxWidth())
    }
}

/** Positive confirmation box (e.g. "check your email"). */
@Composable
fun InlineSuccess(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.fillMaxWidth().clip(shape).background(AppColors.Green.copy(alpha = 0.08f))
            .border(BorderStroke(1.dp, AppColors.Green.copy(alpha = 0.25f)), shape).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text("✅  $text", style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Green, lineHeight = 20.sp), modifier = Modifier.fillMaxWidth())
    }
}

/** Centered spinner block for list screens. */
@Composable
fun LoadingBlock(label: String = tr("جاري التحميل...", "Loading..."), modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PulsingIllustration(AppIcon.Receipt, AppColors.Mint, AppColors.Gold)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

/** Empty list or recoverable failure: big emoji, title, detail and an optional action. */
@Composable
fun EmptyState(
    emoji: String,
    title: String,
    detail: String,
    modifier: Modifier = Modifier,
    action: Pair<String, () -> Unit>? = null,
) {
    AppCard(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(emoji, fontSize = 40.sp)
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(detail, style = MaterialTheme.typography.bodySmall.copy(lineHeight = 21.sp), textAlign = TextAlign.Center)
            if (action != null) GoldButton(action.first, action.second, Modifier.fillMaxWidth())
        }
    }
}

/** Confirm/cancel dialog for destructive actions (leave group, delete account…). */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            Modifier.fillMaxWidth().clip(shape).background(AppColors.Card).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(message, style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2))
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftButton(tr("إلغاء", "Cancel"), onDismiss, Modifier.weight(1f))
                if (danger) DangerButton(confirmLabel, onConfirm, Modifier.weight(1f)) else GoldButton(confirmLabel, onConfirm, Modifier.weight(1f))
            }
        }
    }
}

/** Bottom-line choice list (e.g. settlement due date presets). The last option can be marked as destructive. */
@Composable
fun ChoiceDialog(title: String, options: List<Pair<String, () -> Unit>>, onDismiss: () -> Unit, dangerLast: Boolean = false) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppColors.Card).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            options.forEachIndexed { i, (label, action) ->
                if (dangerLast && i == options.lastIndex) DangerButton(label, action, Modifier.fillMaxWidth())
                else SoftButton(label, action, Modifier.fillMaxWidth())
            }
            GhostButton(tr("إلغاء", "Cancel"), onDismiss, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun DangerButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier.clip(shape).background(AppColors.Blush)
            .clickableNoRipple(onClick).padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Red), textAlign = TextAlign.Center) }
}
