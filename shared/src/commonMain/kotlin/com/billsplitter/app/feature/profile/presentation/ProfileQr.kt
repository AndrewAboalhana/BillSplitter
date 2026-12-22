/**
 * ProfileQr — personal QR dialog and the story share card (canvas "Profile — Share card").
 * The card never shows amounts or places.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import io.github.alexzhirkevich.qrose.options.roundCorners
import io.github.alexzhirkevich.qrose.options.solid
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.billsplitter.app.core.deeplink.ProfileLinks
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.PillStyle
import com.billsplitter.app.core.ui.TextLink
import com.billsplitter.app.feature.profile.domain.model.MyProfile

@Composable
fun ProfileQrImage(username: String, size: Dp, modifier: Modifier = Modifier) {
    val qr = io.github.alexzhirkevich.qrose.rememberQrCodePainter(
        data = ProfileLinks.webLink(username),
        shapes = io.github.alexzhirkevich.qrose.options.QrShapes(
            darkPixel = io.github.alexzhirkevich.qrose.options.QrPixelShape.roundCorners(),
            ball = io.github.alexzhirkevich.qrose.options.QrBallShape.roundCorners(.25f),
            frame = io.github.alexzhirkevich.qrose.options.QrFrameShape.roundCorners(.25f),
        ),
        colors = io.github.alexzhirkevich.qrose.options.QrColors(dark = io.github.alexzhirkevich.qrose.options.QrBrush.solid(AppColors.Hero)),
    )
    Box(modifier.size(size).clip(RoundedCornerShape(size * 0.14f)).background(Color.White).padding(size * 0.08f)) {
        Image(qr, contentDescription = tr("كود QR لبروفايلك", "Your profile QR code"), modifier = Modifier.fillMaxSize())
    }
}

@Composable
fun ProfileQrDialog(profile: MyProfile, onShare: () -> Unit, onPickUsername: () -> Unit, onClose: () -> Unit) {
    val username = profile.username
    Dialog(onDismissRequest = onClose) {
        if (username == null) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppColors.Card).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("▦", color = AppColors.Gold, fontSize = 40.sp)
                Text(tr("محتاج @username الأول", "You need a @username first"), color = AppColors.Text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(tr("الـ QR ولينك بروفايلك بيتعملوا من الـ @username بتاعك. اختاره مرة واحدة وخلاص.", "Your QR and profile link come from your @username. Pick it once."), color = AppColors.Text2, fontSize = 13.sp)
                PillButton(tr("اختار @username", "Pick a @username"), onPickUsername, Modifier.fillMaxWidth())
                TextLink(tr("بعدين", "Later"), onClose, Modifier.fillMaxWidth(), color = AppColors.Text2)
            }
            return@Dialog
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppColors.Card).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AvatarImage(profile.avatarUrl, profile.name, 56.dp)
            Text(profile.name, color = AppColors.Text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("@$username", color = AppColors.Text2, fontSize = 13.sp)
            ProfileQrImage(username, 200.dp)
            Text(tr("صاحبك يصوّره من كاميرا موبايله ويضيفك", "Your friend scans it with their camera to add you"), color = AppColors.Text2, fontSize = 12.sp)
            PillButton(tr("شارك اللينك", "Share link"), onShare, Modifier.fillMaxWidth(), icon = com.billsplitter.app.core.ui.AppIcon.Share)
            TextLink(tr("تمام", "Done"), onClose, Modifier.fillMaxWidth(), color = AppColors.Text2)
        }
    }
}

/** Story card + share/close. [layer] records the card so the screen can export it as PNG. */
@Composable
fun ShareCardDialog(profile: MyProfile, layer: GraphicsLayer, onShare: () -> Unit, onClose: () -> Unit) {
    val username = profile.username ?: return
    Dialog(onDismissRequest = onClose) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.drawWithContent { layer.record { this@drawWithContent.drawContent() }; drawLayer(layer) }
                    .clip(RoundedCornerShape(32.dp)).background(AppColors.CardDeep).padding(20.dp),
            ) {
                ProMemberCard(profile.accent, shine = false) {
                    ProCardHeader()
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LevelAvatar(profile.avatarUrl, profile.name, profile.stats.level, profile.stats.levelProgress, 104.dp)
                        Text(profile.name, color = AppColors.CardInk, fontWeight = FontWeight.Bold, fontSize = 26.sp)
                        profile.title?.let { Text(it.label, color = AppColors.Action, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
                    }
                    StatRow(
                        listOf(
                            localDigits(profile.stats.expenses) to tr("مصروف", "expenses"),
                            "${localDigits(profile.stats.streak)} 🔥" to tr("سلسلة", "streak"),
                            localDigits(profile.stats.badgesGot) to tr("شارات", "badges"),
                        ),
                        big = true,
                    )
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AppColors.Action).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        ProfileQrImage(username, 72.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(tr("ضيفني على Split", "Add me on Split"), color = AppColors.OnAction, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("@$username", color = AppColors.OnAction, fontSize = 13.sp)
                        }
                    }
                }
            }
            Text(tr("المبالغ والأماكن مش بتظهر في الكارت", "Amounts and places never appear on the card"), color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(tr("قفل", "Close"), onClose, Modifier.weight(1f), style = PillStyle.Ghost)
                PillButton(tr("شارك", "Share"), onShare, Modifier.weight(1f), icon = com.billsplitter.app.core.ui.AppIcon.Share)
            }
        }
    }
}
