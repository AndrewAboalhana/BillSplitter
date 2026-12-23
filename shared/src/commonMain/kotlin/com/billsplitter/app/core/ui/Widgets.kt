/**
 * Widgets
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import com.billsplitter.app.core.i18n.tr
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.tooling.preview.Preview

/** Figma "UploadZone" (web .upload-zone): dashed card; tap = gallery, with explicit gallery/camera buttons for phones. */
@Composable
fun UploadZone(onGallery: () -> Unit, onCamera: () -> Unit, modifier: Modifier = Modifier) {
    val border = AppColors.Border2
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(AppColors.Card)
            .drawBehind {
                drawRoundRect(
                    color = border,
                    cornerRadius = CornerRadius(28.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
                )
            }
            .clickable(onClick = onGallery)
            .padding(horizontal = 20.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppLogo(64.dp)
        Text(tr("ارفع صورة الفاتورة", "Upload the receipt photo"), style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
        Text(
            tr("اضغط أو اختار الصورة هنا\nوالباقي علينا: بنستخرج الأصناف والأسعار", "Tap or pick the photo here\nand we'll handle the rest: we extract the items and prices"),
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            textAlign = TextAlign.Center,
        )
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton(tr("🖼️ معرض", "🖼️ Gallery"), onGallery, Modifier.weight(1f))
            GhostButton(tr("📸 كاميرا", "📸 Camera"), onCamera, Modifier.weight(1f))
        }
    }
}

/** Figma "ConsentDialog": explicit consent before a receipt photo is sent to a third-party AI (Apple 5.1.2(i)). */
@Composable
fun ConsentDialog(onAccept: () -> Unit, onDismiss: () -> Unit) {
    // Canvas "New bill + AI consent": bottom sheet over a 45% ink scrim, not a centred dialog.
    Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0x730E1A14)).clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) { ConsentCard(onAccept, onDismiss) }
    }
}

@Composable
private fun ConsentCard(onAccept: () -> Unit, onDismiss: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(AppColors.Card)
            .clickable(enabled = false) {}.padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).size(width = 40.dp, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(AppColors.Border))
        IconTile(AppIcon.Check, AppColors.Mint, AppColors.OnMint, size = 52.dp, iconSize = 26.dp)
        Text(tr("نبعت صورة الفاتورة للمعالجة؟", "Send the receipt photo for processing?"), style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp))
        Text(
            tr(
                "علشان نطلع الأصناف، الصورة بتتبعت مشفّرة لسيرفرنا ومنه لخدمة ذكاء اصطناعي: Gemini من Google، ولو مش متاحة يبقى OpenAI أو Anthropic. مش بنحفظ الصورة ولا بنسجّلها، وتقدر تسحب موافقتك من الإعدادات.",
                "To read the items, the photo is sent encrypted to our server and from there to an AI service: Google's Gemini, or OpenAI or Anthropic if Gemini is unavailable. We don't store or log the photo, and you can withdraw consent in Settings.",
            ),
            style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2, lineHeight = 24.sp),
        )
        PillButton(tr("موافق", "Agree"), onAccept, Modifier.fillMaxWidth())
        TextLink(tr("مش دلوقتي", "Not now"), onDismiss, color = AppColors.Text2, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Preview
@Composable
private fun WidgetsPreview() {
    AppTheme {
        Box(Modifier.background(AppColors.Bg).padding(15.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                UploadZone({}, {})
                ConsentCard({}, {})
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldButton(tr("موافق", "Agree"), {}, Modifier.weight(1f))
                    GhostButton(tr("رجوع", "Back"), {}, Modifier.weight(1f))
                    AddButton({})
                    DelButton({})
                }
            }
        }
    }
}
