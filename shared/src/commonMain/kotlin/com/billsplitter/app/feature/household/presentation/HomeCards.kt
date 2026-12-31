/**
 * HomeCards — «بيتنا» on the Home screen: what is missing (with a one-tap "+"), and the next bill (design "bills" board 1).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.ChipKind
import com.billsplitter.app.core.ui.LocalFeatureTag
import com.billsplitter.app.core.ui.StatusChip
import com.billsplitter.app.feature.household.domain.HomeStart
import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.model.HomeOverview
import com.billsplitter.app.feature.household.presentation.bills.BillRow
import com.billsplitter.app.feature.household.presentation.bills.peopleLine
import com.billsplitter.app.feature.household.presentation.shopping.thingsLabel
import com.billsplitter.app.feature.update.domain.model.Flags

/** [onOpen] gets the tab and what to do there. */
@Composable
internal fun HomeGroupCards(home: HomeOverview, catalog: HomeCatalog, shopping: Boolean, bills: Boolean, onOpen: (HomeTab, HomeStart?) -> Unit) {
    fun picture(key: String) = catalog[key]?.let { Picture(it.art, it.tint) } ?: Picture(catalog["crackers"]?.art.orEmpty(), "#E2AE6C")
    if (shopping) HomeCard(v = 16.dp) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { onOpen(HomeTab.Shopping, null) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Title(tr("هات معاك", "Shopping list"), Flags.HOME_SHOPPING)
                Text(
                    "${home.name} · " + when {
                        home.iAmShopping -> tr("إنت بتشتري دلوقتي", "You're shopping now"); home.shopperName != null -> tr("${home.shopperName} بيشتري دلوقتي", "${home.shopperName} is shopping now")
                        home.count == 0 -> tr("مش ناقصكم حاجة", "nothing needed"); else -> tr("محتاجين ${thingsLabel(home.count)}", "${thingsLabel(home.count)} needed")
                    }, style = sub(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            AppIconView(AppIcon.ChevronLeft, size = 18.dp)
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            home.itemKeys.take(4).forEach { k -> PictureTile(picture(k), 56.dp, Modifier.clip(RoundedCornerShape(19.dp)).clickable(role = Role.Button) { onOpen(HomeTab.Shopping, HomeStart.List) }) }
            Box(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(19.dp)).background(AppColors.Action).clickable(role = Role.Button) { onOpen(HomeTab.Shopping, HomeStart.Write) }.semantics { contentDescription = tr("ضيف", "Add") }, contentAlignment = Alignment.Center) {
                AppIconView(AppIcon.Plus, size = 24.dp, tint = AppColors.OnAction)
            }
        }
    }
    val b = home.bill
    if (bills && b != null) HomeCard(v = 6.dp) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { onOpen(HomeTab.Bills, null) }.padding(top = 8.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Title(tr("فواتير البيت", "Home bills"), Flags.HOME_BILLS) }; AppIconView(AppIcon.ChevronLeft, size = 18.dp)
        }
        val k = catalog.bill(b.kind); val name = if (k != null && (b.name == k.nameAr || b.name == k.nameEn)) k.name else b.name
        BillRow(
            k?.let { Picture(it.art, it.tint) } ?: picture(""), name, b.cents?.let { homeMoney(it, home.currency) }, b.daysLeft, peopleLine(b.people, b.shared, b.paidCount, b.claimedBy),
            button = if (b.isMine) tr("دفعتها", "I paid") else null, lime = b.daysLeft < 28, onButton = { onOpen(HomeTab.Bills, HomeStart.Pay(b.id)) }, onClick = { onOpen(HomeTab.Bills, null) },
        )
    }
}

@Composable
private fun Title(text: String, flag: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Text(text, style = strong(18)); LocalFeatureTag.current(flag)?.let { StatusChip(it, ChipKind.Lime) } }
}

/** Nobody made a home yet: one card that says what it is for. */
@Composable
internal fun HomeStartCard(catalog: HomeCatalog, onClick: () -> Unit, onDismiss: () -> Unit) {
    HomeCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { Title(tr("ناقص البيت إيه؟", "What does home need?"), Flags.HOME_SHOPPING); Text(tr("ليستة واحدة لكل اللي في البيت", "One list for everyone at home"), style = sub()) }
            Box(Modifier.clip(androidx.compose.foundation.shape.CircleShape).clickable(role = Role.Button, onClick = onDismiss).semantics { contentDescription = tr("اخفيها", "Hide") }.padding(8.dp)) { AppIconView(AppIcon.Close, size = 18.dp, tint = AppColors.Text2) }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) { listOf("baladi-bread", "tomatoes", "eggs", "milk").mapNotNull { catalog[it] }.forEach { PictureTile(Picture(it.art, it.tint), 56.dp) } }
    }
}
