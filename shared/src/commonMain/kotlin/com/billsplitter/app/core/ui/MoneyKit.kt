/**
 * MoneyKit — amount with a small currency, lime period tabs and the link row under insight cards.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr

/** "EGP" -> "ج.م" in Arabic; other codes as they are. */
fun currencyName(code: String): String = if (code == "EGP" || code.isBlank()) tr("ج.م", "EGP") else code

/** Bold amount + small muted currency (the number always reads first in both directions). */
@Composable
fun MoneyText(
    cents: Long,
    currency: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 18.sp,
    color: Color = AppColors.Text,
    unitColor: Color = AppColors.Text2,
    unitSize: TextUnit = 12.sp,
    whole: Boolean = false,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(if (size.value > 30) 8.dp else 4.dp)) {
        Text(cents.groupedCents(whole), Modifier.alignByBaseline(), style = MaterialTheme.typography.titleMedium.copy(color = color, fontSize = size, lineHeight = size * 1.25f, fontWeight = FontWeight.Bold), maxLines = 1)
        Text(currencyName(currency), Modifier.alignByBaseline(), style = MaterialTheme.typography.bodySmall.copy(color = unitColor, fontSize = unitSize, fontWeight = FontWeight.Medium), maxLines = 1)
    }
}

/** Period tabs of the summary / analysis screens: card track, lime selected pill. */
@Composable
fun LimeTabs(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    Row(modifier.fillMaxWidth().clip(CircleShape).background(AppColors.Card).border(BorderStroke(1.dp, AppColors.Border), CircleShape).padding(4.dp)) {
        options.forEachIndexed { i, o ->
            Box(
                Modifier.weight(1f).height(40.dp).clip(CircleShape).background(if (i == selected) AppColors.Action else Color.Transparent).clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(o, style = MaterialTheme.typography.labelLarge.copy(color = if (i == selected) AppColors.OnAction else AppColors.Text2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold), maxLines = 1) }
        }
    }
}

/** Divider + "see what's behind this" row. [expanded] turns the arrow down. */
@Composable
fun MoreRow(text: String, expanded: Boolean, onClick: () -> Unit) {
    RowDivider()
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnMint, fontSize = 13.sp, fontWeight = FontWeight.Medium))
        AppIconView(AppIcon.ChevronLeft, Modifier.graphicsLayer(rotationZ = if (!expanded) 0f else if (com.billsplitter.app.core.i18n.I18n.isRtl) -90f else 90f), size = 16.dp, tint = AppColors.OnMint)
    }
}
