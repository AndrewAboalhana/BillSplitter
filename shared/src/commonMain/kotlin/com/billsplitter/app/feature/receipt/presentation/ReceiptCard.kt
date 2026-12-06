package com.billsplitter.app.feature.receipt.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme

/** The themed receipt (Figma R1–R3, R5 preview). Pure drawing; the share path renders the same data as text for now. */
@Composable
fun ReceiptCard(data: ReceiptData, theme: ReceiptTheme, caption: String, watermark: Boolean, modifier: Modifier = Modifier) {
    val paper = Color(theme.paper)
    val ink = Color(theme.ink)
    val accent = Color(theme.accent)
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(paper).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (theme.emojis.isNotEmpty()) Text(theme.emojis.joinToString("  "), fontSize = 26.sp)
        Text("🧾 قسّم الحساب", style = MaterialTheme.typography.titleMedium.copy(color = ink, fontWeight = FontWeight.Bold))
        Box(Modifier.fillMaxWidth().height1().drawBehind {
            drawLine(ink.copy(alpha = 0.4f), Offset(0f, 0f), Offset(size.width, 0f), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
        })
        data.lines.forEach { l ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(l.name, style = MaterialTheme.typography.bodyMedium.copy(color = ink))
                Text("${l.amount} ${data.currency}", style = MaterialTheme.typography.bodyMedium.copy(color = ink))
            }
        }
        Box(Modifier.fillMaxWidth().height1().drawBehind {
            drawLine(ink.copy(alpha = 0.4f), Offset(0f, 0f), Offset(size.width, 0f), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
        })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("الإجمالي", style = MaterialTheme.typography.titleMedium.copy(color = ink, fontWeight = FontWeight.Bold))
            Text("${data.total} ${data.currency}", style = MaterialTheme.typography.titleMedium.copy(color = accent, fontWeight = FontWeight.Bold))
        }
        if (caption.isNotBlank()) Text(caption, style = MaterialTheme.typography.bodyMedium.copy(color = ink, textAlign = TextAlign.Center))
        Text(
            theme.stamp,
            modifier = Modifier.rotate(-8f).padding(top = 4.dp),
            style = MaterialTheme.typography.titleMedium.copy(color = accent, fontWeight = FontWeight.Bold),
        )
        if (watermark) Text("اتقسم بتطبيق قسّم الحساب", style = MaterialTheme.typography.labelSmall.copy(color = ink.copy(alpha = 0.5f)))
    }
}

private fun Modifier.height1(): Modifier = this.height(1.dp)
