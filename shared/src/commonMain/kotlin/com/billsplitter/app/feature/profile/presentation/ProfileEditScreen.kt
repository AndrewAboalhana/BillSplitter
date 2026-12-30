/**
 * ProfileEditScreen — "تعديل البروفايل" (canvas "Profile — Edit").
 *
 * Photo (gallery → compressed 512px JPEG ≈ 50 KB → Storage), name, @username with live availability,
 * InstaPay, Pro-only preset title chips and card colors (locked with 👑 for free), private-profile switch, save.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.platform.compressToJpeg
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.LabeledField
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.TextLink
import com.billsplitter.app.feature.profile.domain.model.ProfileAccent
import com.billsplitter.app.feature.profile.domain.model.ProfileTitle
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProfileEditScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPro: () -> Unit,
    viewModel: ProfileViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val picker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        if (file != null) scope.launch {
            val jpeg = withContext(Dispatchers.Default) { runCatching { compressToJpeg(file.readBytes(), maxSide = 512, quality = 80) }.getOrNull() }
            if (jpeg != null) viewModel.onIntent(ProfileIntent.PhotoPicked(jpeg))
        }
    }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            ProfileUiEffect.Navigation.NavigateBack -> onNavigateBack()
            ProfileUiEffect.Navigation.ToPro -> onNavigateToPro()
            ProfileUiEffect.Navigation.ToEdit, ProfileUiEffect.Navigation.ToAnalysis, is ProfileUiEffect.Navigation.ToPublicProfile -> Unit
            ProfileUiEffect.Ui.PickPhoto -> picker.launch()
            is ProfileUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is ProfileUiEffect.Ui.ShareText, is ProfileUiEffect.Ui.ShareCardImage -> Unit
        }
    }
    ProfileEditContent(uiState, snackbar, viewModel::onIntent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditContent(uiState: ProfileUiState, snackbar: SnackbarHostState, onIntent: (ProfileIntent) -> Unit) {
    StepScaffold(
        snackbar = snackbar, title = tr("تعديل البروفايل", "Edit profile"), topBack = { onIntent(ProfileIntent.BackClicked) },
        bottomLabel = if (uiState.isSaving) tr("جاري الحفظ...", "Saving...") else tr("احفظ", "Save"),
        bottomEnabled = uiState.canSave, onBottomClick = { onIntent(ProfileIntent.SaveClicked) },
    ) {
        val p = uiState.profile
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.clickable { onIntent(ProfileIntent.PhotoClicked) }) {
                AvatarImage(p?.avatarUrl, uiState.editName.ifBlank { p?.name.orEmpty() }, 96.dp)
                Box(
                    Modifier.align(Alignment.BottomEnd).size(32.dp).clip(CircleShape).background(AppColors.Action).border(3.dp, AppColors.Bg, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { com.billsplitter.app.core.ui.AppIconView(com.billsplitter.app.core.ui.AppIcon.Camera, size = 15.dp, tint = AppColors.OnAction) }
            }
            Text(
                if (uiState.isUploadingAvatar) tr("جاري رفع الصورة...", "Uploading photo...") else tr("غيّر الصورة", "Change photo"),
                color = AppColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable { onIntent(ProfileIntent.PhotoClicked) },
            )
            if (p?.avatarUrl != null) TextLink(tr("شيل الصورة", "Remove photo"), { onIntent(ProfileIntent.RemovePhotoClicked) }, color = AppColors.Text2)
        }
        LabeledField(tr("الاسم", "Name")) {
            AppField(uiState.editName, { onIntent(ProfileIntent.NameChanged(it)) }, tr("اسمك", "Your name"), Modifier.fillMaxWidth())
        }
        LabeledField("@username") {
            AppField(
                uiState.editUsername, { onIntent(ProfileIntent.UsernameChanged(it)) }, "andrew", Modifier.fillMaxWidth(),
                isError = uiState.usernameStatus == UsernameStatus.Taken || uiState.usernameStatus == UsernameStatus.Invalid,
                trailing = {
                    val (txt, color) = when (uiState.usernameStatus) {
                        UsernameStatus.Available -> tr("✓ متاح", "✓ Available") to AppColors.Green
                        UsernameStatus.Taken -> tr("محجوز", "Taken") to AppColors.Red
                        UsernameStatus.Invalid -> tr("مش صالح", "Invalid") to AppColors.Red
                        UsernameStatus.Checking -> "…" to AppColors.Text2
                        UsernameStatus.Idle -> "" to AppColors.Text2
                    }
                    if (txt.isNotEmpty()) Text(txt, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 8.dp))
                },
            )
            Text(tr("حروف إنجليزي صغيرة وأرقام و _ · ده اللي في لينك بروفايلك", "Lowercase letters, digits and _ · used in your profile link"), color = AppColors.Text2, fontSize = 11.sp)
        }
        LabeledField(tr("لينك الدفع (إنستاباي)", "Payment link (InstaPay)")) {
            AppField(uiState.editInstapay, { onIntent(ProfileIntent.InstapayChanged(it)) }, "name@instapay", Modifier.fillMaxWidth())
            Text(tr("بيظهر بس لأعضاء جروباتك", "Only shown to your group members"), color = AppColors.Text2, fontSize = 11.sp)
        }

        ProSectionTitle(tr("لقبك", "Your title"), uiState.isPro)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(tr("بدون", "None"), uiState.editTitle == null, uiState.isPro) { onIntent(ProfileIntent.TitleSelected(null)) }
            ProfileTitle.entries.forEach { t -> Chip(t.label, uiState.editTitle == t, uiState.isPro) { onIntent(ProfileIntent.TitleSelected(t)) } }
        }
        ProSectionTitle(tr("لون الكارت", "Card color"), uiState.isPro)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileAccent.entries.forEach { a ->
                val selected = uiState.isPro && uiState.editAccent == a
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color(a.card))
                        .border(if (selected) 3.dp else 1.dp, if (selected) AppColors.Action else AppColors.Border, CircleShape)
                        .clickable { onIntent(ProfileIntent.AccentSelected(a)) },
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.size(14.dp).clip(CircleShape).background(Color(a.glow))) }
            }
        }

        SplitCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(tr("بروفايل خاص", "Private profile"), style = MaterialTheme.typography.titleMedium)
                    Text(tr("محدش يشوفه غير اللي معاك في جروب", "Only people who share a group with you can see it"), color = AppColors.Text2, fontSize = 12.sp)
                }
                Switch(
                    uiState.editPrivate, { onIntent(ProfileIntent.PrivateToggled(it)) },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = AppColors.Action, checkedThumbColor = AppColors.OnAction, checkedBorderColor = AppColors.Action,
                        uncheckedTrackColor = AppColors.Bg3, uncheckedThumbColor = AppColors.Text2, uncheckedBorderColor = AppColors.Text2,
                    ),
                )
            }
        }
        Text(
            tr("🔒 المبالغ والأماكن وصحابك عمرهم ما بيظهروا لحد في البروفايل", "🔒 Amounts, places and friends never show on your profile"),
            color = AppColors.Text2, fontSize = 12.sp,
        )
    }
}

@Composable
private fun ProSectionTitle(text: String, isPro: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, style = MaterialTheme.typography.titleMedium)
        Text(
            if (isPro) "PRO" else "👑 PRO", Modifier.clip(CircleShape).background(AppColors.Action).padding(horizontal = 8.dp, vertical = 2.dp),
            color = AppColors.OnAction, fontSize = 10.sp, fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Text(
        text,
        Modifier.clip(shape).background(if (selected) AppColors.Hero else AppColors.Bg3)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        color = when { selected -> AppColors.OnHero; enabled -> AppColors.Text; else -> AppColors.Text2 },
        fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
    )
}
