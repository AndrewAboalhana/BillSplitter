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
            .clip(RoundedCornerShape(20.dp))
            .background(AppColors.Card)
            .drawBehind {
                drawRoundRect(
                    color = border,
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
                )
            }
            .clickable(onClick = onGallery)
            .padding(horizontal = 20.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("📸", fontSize = 52.sp)
        Text("ارفع صورة الفاتورة", style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
        Text(
            "اضغط أو اختار الصورة هنا\nالـ AI هيستخرج الأصناف والأسعار أوتوماتيك",
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            textAlign = TextAlign.Center,
        )
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton("🖼️ معرض", onGallery, Modifier.weight(1f))
            GhostButton("📸 كاميرا", onCamera, Modifier.weight(1f))
        }
    }
}

private val scanMessages = listOf("بيقرأ الفاتورة...", "بيستخرج الأصناف...", "بيحسب الأسعار...", "لحظة وهيخلص...")

/** Figma "ScanLoader" (web .ai-loading): orbiting rings, receipt orb, rotating message, bouncing dots. */
@Composable
fun ScanLoader(messageIndex: Int, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "scan")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "spin")
    Column(modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(132.dp)) {
                rotate(-spin * 0.64f) {
                    drawCircle(AppColors.Purple.copy(alpha = 0.15f), radius = size.minDimension / 2 - 1.dp.toPx(), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))))
                }
                rotate(spin) {
                    drawCircle(AppColors.Gold.copy(alpha = 0.22f), radius = 54.dp.toPx(), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))))
                }
            }
            Box(
                Modifier.size(88.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(AppColors.Gold.copy(alpha = 0.18f), AppColors.PurpleDeep.copy(alpha = 0.12f))))
                    .border(BorderStroke(2.dp, AppColors.Gold.copy(alpha = 0.35f)), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("🧾", fontSize = 40.sp) }
        }
        Text(
            scanMessages[messageIndex % scanMessages.size],
            style = MaterialTheme.typography.titleLarge.copy(color = AppColors.Gold),
            modifier = Modifier.padding(top = 22.dp),
        )
        Text("الـ AI بيستخرج الأصناف والأسعار", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 7.dp))
        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            repeat(3) { i ->
                val a by t.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(600, delayMillis = i * 220, easing = LinearEasing), RepeatMode.Reverse),
                    label = "dot$i",
                )
                Box(Modifier.size(8.dp).alpha(a).clip(CircleShape).background(AppColors.Gold))
            }
        }
    }
}

/** Figma "ErrorCard". */
@Composable
fun ErrorCard(title: String, detail: String, primary: Pair<String, () -> Unit>, secondary: Pair<String, () -> Unit>) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(AppColors.Red.copy(alpha = 0.06f))
            .border(BorderStroke(1.dp, AppColors.Red.copy(alpha = 0.25f)), shape).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("❌", fontSize = 36.sp)
        Text(title, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Red))
        Text(
            detail,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(AppColors.Bg3).padding(horizontal = 10.dp, vertical = 8.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton(secondary.first, secondary.second, Modifier.weight(1f))
            GhostButton(primary.first, primary.second, Modifier.weight(1f))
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
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.widthIn(max = 326.dp).fillMaxWidth().clip(shape).background(AppColors.Bg2)
            .border(BorderStroke(1.dp, AppColors.Border2), shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("إرسال صورة الفاتورة للـ AI", style = MaterialTheme.typography.titleLarge)
        Text(
            "عشان نستخرج الأصناف، صورة الفاتورة هتتبعت مباشرة من جهازك لخدمة الـ AI اللي اخترتها " +
                "(Google Gemini أو OpenAI) باستخدام الـ API key بتاعك. التطبيق نفسه مابيخزنش ولا بيشوف الصورة. موافق؟",
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldButton("موافق", onAccept, Modifier.weight(1f))
            GhostButton("لأ", onDismiss, Modifier.weight(1f))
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
                ErrorCard("فشل استخراج الفاتورة", "HTTP 404: This model is no longer available", "↩ جرب تاني" to {}, "✏️ أدخل يدوياً" to {})
                ScanLoader(0)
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
