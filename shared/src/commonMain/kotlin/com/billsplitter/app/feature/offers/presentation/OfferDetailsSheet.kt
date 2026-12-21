/**
 * OfferDetailsSheet — bottom sheet opened by tapping an offer card (Home carousel or Notifications).
 *
 * - Lime/forest header with the deal headline, badge and shop name + place type.
 * - Optional rows: address, details/terms, valid-until date, phone.
 * - "افتح على الخريطة" opens the place in the maps app (Google Maps link or lat/lng); hidden when the offer has no location.
 * - Nothing about the user's own location is read; we only open the shop's place.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.offers.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.PillStyle
import com.billsplitter.app.core.ui.friendlyDate
import com.billsplitter.app.feature.offers.domain.model.Offer
import com.billsplitter.app.feature.offers.domain.model.PlaceType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfferDetailsSheet(offer: Offer, onDismiss: () -> Unit) {
    val uri = LocalUriHandler.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = AppColors.Bg) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(AppColors.Hero).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    offer.badge.ifBlank { tr("مع split.", "with split.") },
                    style = MaterialTheme.typography.labelSmall.copy(color = AppColors.Action, fontWeight = FontWeight.SemiBold),
                )
                Text(offer.title, style = MaterialTheme.typography.headlineSmall.copy(color = AppColors.Action, fontWeight = FontWeight.Bold, fontSize = 26.sp))
                val kind = when (offer.placeType) { PlaceType.Restaurant -> tr("مطعم", "Restaurant"); PlaceType.Cafe -> tr("كافيه", "Café"); else -> null }
                Text(listOfNotNull(offer.shopName, kind).joinToString(" · "), style = MaterialTheme.typography.titleSmall.copy(color = AppColors.OnHero))
                if (offer.subtitle.isNotBlank()) Text(offer.subtitle, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f)))
            }
            if (offer.address.isNotBlank()) InfoRow(AppIcon.MapPin, offer.address)
            if (offer.details.isNotBlank()) InfoRow(AppIcon.Info, offer.details)
            offer.endsAtMs?.let { InfoRow(AppIcon.Clock, tr("العرض شغال لحد ", "Valid until ") + friendlyDate(it)) }
            if (offer.phone.isNotBlank()) InfoRow(AppIcon.Phone, offer.phone)
            offer.mapLink?.let { link ->
                PillButton(tr("افتح على الخريطة", "Open in Maps"), { runCatching { uri.openUri(link) } }, Modifier.fillMaxWidth(), icon = AppIcon.MapPin)
            }
            if (offer.phone.isNotBlank()) {
                PillButton(tr("اتصل", "Call"), { runCatching { uri.openUri("tel:" + offer.phone.filter { it.isDigit() || it == '+' }) } }, Modifier.fillMaxWidth(), style = PillStyle.Ghost, icon = AppIcon.Phone)
            }
        }
    }
}

@Composable
private fun InfoRow(icon: AppIcon, text: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        AppIconView(icon, size = 18.dp, tint = AppColors.Text2)
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
