/**
 * ForceUpdateScreen — Split identity, full forest screen that replaces the whole app when this build is below
 * min_version: teal disc + tilted lime bar decoration, lime round badge with the refresh mark, "لازم تحدّث التطبيق",
 * the server message (or a default), lime "حدّث دلوقتي" (→ store) and a small "النسخة الحالية N" note. No way back.
 * Also holds [UpdateAvailableDialog] (optional update: "حدّث" / "بعدين").
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.update.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.platform.PlatformBackHandler
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.PillButton

@Composable
fun ForceUpdateScreen(message: String, versionName: String, onUpdate: () -> Unit) {
    // Swallow back: the old build must not be used.
    PlatformBackHandler(enabled = true) {}
    Box(Modifier.fillMaxSize().background(AppColors.Hero)) {
        Box(Modifier.align(Alignment.TopEnd).offset(x = 60.dp, y = 40.dp).size(220.dp).clip(CircleShape).background(AppColors.Accent.copy(alpha = 0.55f)))
        Box(Modifier.align(Alignment.TopStart).offset(x = 70.dp, y = 10.dp).size(36.dp, 170.dp).rotate(18f).clip(RoundedCornerShape(18.dp)).background(AppColors.Action))
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(84.dp).clip(CircleShape).background(AppColors.Action), contentAlignment = Alignment.Center) {
                Text("↻", style = MaterialTheme.typography.headlineLarge.copy(color = AppColors.OnAction, fontSize = 40.sp, fontWeight = FontWeight.Bold))
            }
            Text(tr("لازم تحدّث التطبيق", "Update required"), style = MaterialTheme.typography.headlineMedium.copy(color = AppColors.OnHero, fontSize = 30.sp, fontWeight = FontWeight.Bold))
            Text(
                message.ifBlank { tr("النسخة دي قديمة ومبقتش شغالة. حدّث Split من المتجر علشان تكمل — كل بياناتك وجروباتك محفوظة.", "This version is no longer supported. Update Split from the store to continue — all your data and groups are safe.") },
                style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.OnHero.copy(alpha = 0.82f), fontSize = 15.sp, lineHeight = 24.sp),
            )
            Spacer(Modifier.weight(1f))
            PillButton(tr("حدّث دلوقتي", "Update now"), onUpdate, Modifier.fillMaxWidth().height(54.dp))
            if (versionName.isNotBlank()) Text(
                tr("النسخة الحالية $versionName", "Current version $versionName"), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.6f), fontSize = 12.sp),
            )
        }
    }
}

@Composable
fun UpdateAvailableDialog(message: String, onUpdate: () -> Unit, onLater: () -> Unit) {
    ConfirmDialog(
        title = tr("فيه نسخة جديدة ✨", "A new version is out ✨"),
        message = message.ifBlank { tr("حدّث Split علشان تاخد آخر المميزات والتحسينات.", "Update Split to get the latest features and fixes.") },
        confirmLabel = tr("حدّث", "Update"),
        onConfirm = onUpdate,
        onDismiss = onLater,
    )
}

/** Maintenance (app_config.maintenance): blocks the app with the dashboard message; retry re-reads the config. */
@Composable
fun MaintenanceScreen(message: String, onRetry: () -> Unit) {
    PlatformBackHandler(enabled = true) {}
    Box(Modifier.fillMaxSize().background(AppColors.Hero)) {
        Box(Modifier.align(Alignment.TopEnd).offset(x = 60.dp, y = 40.dp).size(220.dp).clip(CircleShape).background(AppColors.Accent.copy(alpha = 0.55f)))
        Box(Modifier.align(Alignment.TopStart).offset(x = 70.dp, y = 10.dp).size(36.dp, 170.dp).rotate(18f).clip(RoundedCornerShape(18.dp)).background(AppColors.Action))
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(84.dp).clip(CircleShape).background(AppColors.Action), contentAlignment = Alignment.Center) {
                Text("🛠", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 38.sp))
            }
            Text(tr("بنظبط حاجة بسرعة", "Quick maintenance"), style = MaterialTheme.typography.headlineMedium.copy(color = AppColors.OnHero, fontSize = 30.sp, fontWeight = FontWeight.Bold))
            Text(message, style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.OnHero.copy(alpha = 0.82f), fontSize = 15.sp, lineHeight = 24.sp))
            Text(tr("كل بياناتك وجروباتك محفوظة.", "All your data and groups are safe."), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.6f), fontSize = 13.sp))
            Spacer(Modifier.weight(1f))
            PillButton(tr("جرّب تاني", "Try again"), onRetry, Modifier.fillMaxWidth().height(54.dp))
        }
    }
}
