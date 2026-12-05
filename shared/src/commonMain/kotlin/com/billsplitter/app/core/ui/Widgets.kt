package com.billsplitter.app.core.ui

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
        Text("ارفع صورة الفاتورة", style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
        Text(
            "اضغط أو اختار الصورة هنا\nوالباقي علينا: بنستخرج الأصناف والأسعار",
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            textAlign = TextAlign.Center,
        )
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton("🖼️ معرض", onGallery, Modifier.weight(1f))
            GhostButton("📸 كاميرا", onCamera, Modifier.weight(1f))
        }
    }
}

/** Figma "ConsentDialog": explicit consent before a receipt photo is sent to a third-party AI (Apple 5.1.2(i)). */
@Composable
fun ConsentDialog(onAccept: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) { ConsentCard(onAccept, onDismiss) }
}

@Composable
private fun ConsentCard(onAccept: () -> Unit, onDismiss: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier.widthIn(max = 340.dp).fillMaxWidth().clip(shape).background(AppColors.Card)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("إرسال صورة الفاتورة للمعالجة", style = MaterialTheme.typography.titleLarge)
        Text(
            "عشان نستخرج الأصناف، صورة الفاتورة هتتبعت بشكل مشفّر لسيرفرنا، ومنه لخدمة Google Gemini للذكاء الاصطناعي. " +
                "مابنخزنش الصورة ولا بنسجّلها. تقدر تسحب موافقتك في أي وقت من الإعدادات. موافق؟",
            style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GoldButton("موافق", onAccept, Modifier.weight(1f))
            SoftButton("إلغاء", onDismiss, Modifier.weight(1f))
        }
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
                    GoldButton("موافق", {}, Modifier.weight(1f))
                    GhostButton("رجوع", {}, Modifier.weight(1f))
                    AddButton({})
                    DelButton({})
                }
            }
        }
    }
}
