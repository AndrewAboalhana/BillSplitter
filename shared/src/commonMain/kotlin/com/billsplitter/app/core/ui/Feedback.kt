package com.billsplitter.app.core.ui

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
fun LoadingBlock(label: String = "جاري التحميل...", modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(color = AppColors.Gold, strokeWidth = 2.5.dp)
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
        val shape = RoundedCornerShape(18.dp)
        Column(
            Modifier.fillMaxWidth().clip(shape).background(AppColors.Bg2).border(BorderStroke(1.dp, AppColors.Border2), shape).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(message, style = MaterialTheme.typography.bodySmall.copy(lineHeight = 21.sp))
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("إلغاء", onDismiss, Modifier.weight(1f))
                if (danger) DangerButton(confirmLabel, onConfirm, Modifier.weight(1f)) else GoldButton(confirmLabel, onConfirm, Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun DangerButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier.clip(shape).background(AppColors.Red.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, AppColors.Red.copy(alpha = 0.4f)), shape)
            .clickableNoRipple(onClick).padding(horizontal = 16.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Red), textAlign = TextAlign.Center) }
}
