/**
 * RecapHomeCard — «قسمتك وصلت» on Home (canvas WrapEntry): year (lime Free / foil Pro), month (sky), and the "2 to go" progress.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.RecapColors
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.feature.profile.presentation.localDigits
import com.billsplitter.app.feature.recap.domain.model.RecapCard

@Composable
fun RecapHomeCard(card: RecapCard, onClick: () -> Unit) {
    val month = card.period.month
    when {
        card.need > 0 -> ProgressCard(card)
        month != null -> MonthCard(card, month, onClick)
        else -> YearHomeCard(card, onClick)
    }
}

@Composable
private fun YearHomeCard(card: RecapCard, onClick: () -> Unit) {
    val foil = rememberLoop(9000)
    val ink = if (card.isPro) RecapColors.Paper else RecapColors.Forest
    Row(
        Modifier.fillMaxWidth().height(148.dp).clip(RoundedCornerShape(26.dp)).background(if (card.isPro) RecapColors.Night else RecapColors.Lime)
            .clickable(role = Role.Button, onClick = onClick).padding(start = 18.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).fillMaxHeight().padding(top = 18.dp, bottom = 16.dp)) {
            Text(tr("قسمتك وصلت", "Your Split is here"), style = title(20, ink))
            val y = localDigits(card.period.year)
            Text(if (card.isPro) tr("سنة $y يوم بيوم، foil", "$y day by day, in foil") else tr("سنة $y في شاشات", "$y in a few screens"), style = caption(ink))
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(tr("شوفها", "See it"), style = title(14, ink))
                AppIconView(AppIcon.ChevronLeft, size = 16.dp, tint = ink)
            }
        }
        Torn(Modifier.size(150.dp, 130.dp), amp = 3.dp, step = 12.dp, drift = 0.4f) {
            BigDigits(RecapCopy.yearRows(card.period.year), 66f, ink, Modifier.fillMaxSize(), foil = if (card.isPro) foil else null)
        }
    }
}

@Composable
private fun MonthCard(card: RecapCard, month: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(RecapColors.Sky).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(62.dp)) { drawStamp(month, RecapColors.Ink, RecapColors.Orange) }
        Column(Modifier.weight(1f)) {
            Text(tr("قسمة ${RecapCopy.month(month)} وصلت", "Your ${RecapCopy.month(month)} is here"), style = title(18, RecapColors.Ink))
            Text(tr("${RecapCopy.outings(card.bills)}، وختم جديد", "${RecapCopy.outings(card.bills)}, and a new stamp"), style = caption(RecapColors.Ink))
        }
        AppIconView(AppIcon.ChevronLeft, size = 20.dp, tint = RecapColors.Ink)
    }
}

@Composable
private fun ProgressCard(card: RecapCard) {
    SplitCard {
        Text(tr("فاضل ${RecapCopy.bills(card.need)} وقسمتك تجهز", "${RecapCopy.bills(card.need)} to go and your Split is ready"), style = title(17, AppColors.Text))
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(card.bills + card.need) { k ->
                Box(Modifier.weight(1f).height(10.dp).clip(CircleShape).background(if (k < card.bills) AppColors.Gold else AppColors.Border))
            }
        }
        Text(tr("قسّم ${RecapCopy.bills(card.need)} كمان قبل آخر السنة.", "Split ${RecapCopy.bills(card.need)} more before the year ends."), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun title(size: Int, ink: Color) = MaterialTheme.typography.titleLarge.copy(color = ink, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.35f).sp)

@Composable
private fun caption(ink: Color) = MaterialTheme.typography.bodySmall.copy(color = ink, fontWeight = FontWeight.Normal, lineHeight = 19.sp)
