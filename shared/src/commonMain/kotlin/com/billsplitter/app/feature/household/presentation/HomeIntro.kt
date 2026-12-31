/**
 * HomeIntro — what a group sees before it becomes a home: what it gives them, and one button.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.IconTile

@Composable
internal fun HomeIntro(pictures: List<Picture>, showShopping: Boolean, showBills: Boolean, enabled: Boolean, busy: Boolean, onTurnOn: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { pictures.take(4).forEach { PictureTile(it, 66.dp) } }
        Spacer(Modifier.height(24.dp))
        Text(tr("خلّي الجروب ده بيتكم", "Make this group your home"), style = h1(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(tr("كل اللي في الجروب يشوفوا ويضيفوا", "Everyone in the group can see and add"), style = sub(15), textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        HomeCard {
            if (showShopping) {
                Feature(AppIcon.Bag, tr("هات معاك", "Shopping list"), tr("أي حد يضيف، واللي نازل يجيب", "Anyone adds, whoever goes out buys"))
                Spacer(Modifier.height(14.dp))
            }
            if (showBills) {
                Feature(AppIcon.Receipt, tr("فواتير البيت", "Home bills"), tr("على مين، وامتى، ونفكّركم قبلها", "Who pays, when, and a reminder before"))
                Spacer(Modifier.height(14.dp))
            }
            Feature(AppIcon.Calc, tr("الحساب لوحده", "Split by itself"), tr("اللي يدفع يقسّمها على البيت بدوسة", "Whoever pays splits it with one tap"))
        }
        Spacer(Modifier.height(22.dp))
        Cta(if (busy) tr("ثانية واحدة...", "One moment...") else tr("شغّلها للجروب ده", "Turn it on for this group"), onTurnOn, kind = CtaKind.Lime, enabled = enabled && !busy)
        if (!enabled) Text(tr("الجروب ده للقراءة بس دلوقتي", "This group is read-only for now"), style = sub(), modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun Feature(icon: AppIcon, title: String, caption: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, AppColors.Mint, AppColors.OnMint, size = 44.dp, iconSize = 20.dp)
        Column(Modifier.weight(1f)) { Text(title, style = strong()); Text(caption, style = sub()) }
    }
}
