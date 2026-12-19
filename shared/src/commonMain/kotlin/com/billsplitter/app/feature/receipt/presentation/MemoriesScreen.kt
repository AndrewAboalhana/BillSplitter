/**
 * MemoriesScreen — canvas "ذكرياتي" (Pro):
 * - top back + title "ذكرياتي";
 * - lime recap strip (sparkle + "YEAR: حفظت N فاتورة حلوة.");
 * - 2-column grid of receipt tiles (170dp, slightly tilted ±1–2°, colours cycle white / forest+lime / peach / sky),
 *   each with a receipt icon, two faint "lines", title and date. Tap → the full saved receipt + "امسح".
 * - lapsed Pro: white note row "عندك N ذكريات تانية محفوظة لما تجدد Pro." + lime renew pill (locked content never
 *   reaches the device; the server returns only ids).
 * - empty → EmptyState pointing at Receipt Studio.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.decodeToImageBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.platform.PlatformBackHandler
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.InfoStrip
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.PillStyle
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.StripKind
import com.billsplitter.app.core.ui.SplitLoader
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMemory
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MemoriesScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPro: () -> Unit,
    viewModel: MemoriesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.onIntent(MemoriesIntent.Refresh) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            MemoriesUiEffect.Navigation.NavigateBack -> onNavigateBack()
            MemoriesUiEffect.Navigation.ToPro -> onNavigateToPro()
        }
    }
    PlatformBackHandler(enabled = uiState.openId != null) { viewModel.onIntent(MemoriesIntent.Closed) }
    MemoriesContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun MemoriesContent(uiState: MemoriesUiState, snackbar: SnackbarHostState, onIntent: (MemoriesIntent) -> Unit) {
    if (uiState.confirmDeleteId != null) {
        ConfirmDialog(tr("مسح الذكرى؟", "Delete this memory?"), tr("الفاتورة دي هتتمسح من ذكرياتك.", "This receipt will be removed from your memories."), tr("امسح", "Delete"), { onIntent(MemoriesIntent.DeleteConfirmed) }, { onIntent(MemoriesIntent.DeleteCancelled) }, danger = true)
    }
    val open = uiState.memories.firstOrNull { it.id == uiState.openId && !it.locked && it.data != null && it.theme != null }
    StepScaffold(snackbar = snackbar, title = open?.title ?: tr("ذكرياتي", "My memories"), topBack = { onIntent(MemoriesIntent.BackClicked) }) {
        when {
            open != null -> {
                // Exactly what was saved: same stage, background, layout and extras (photo only on the phone that saved it).
                val photo = remember(uiState.openPhoto) { uiState.openPhoto?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() } }
                ReceiptStage(open.data!!, open.theme!!, open.caption, watermark = open.style?.watermark ?: true, style = open.style ?: ReceiptStyle.Default, photo = photo)
                PillButton(tr("امسح", "Delete"), { onIntent(MemoriesIntent.DeleteClicked(open.id)) }, Modifier.fillMaxWidth(), style = PillStyle.Danger)
            }
            uiState.isLoading && !uiState.loaded -> SplitLoader(modifier = Modifier.fillMaxWidth().padding(top = 40.dp))
            uiState.memories.isEmpty() -> EmptyState(AppIcon.Image, tr("مفيش ذكريات لسه", "No memories yet"), tr("احفظ فاتورتك من ستوديو الفاتورة وهتلاقيها هنا.", "Save your receipt from Receipt Studio and you'll find it here."))
            else -> {
                if (uiState.errorMessage != null) InfoStrip(uiState.errorMessage, StripKind.Error)
                if (uiState.recapYear != null && uiState.recapCount > 0) RecapStrip(uiState.recapYear!!, uiState.recapCount)
                val visible = uiState.memories.filter { !it.locked && it.data != null }
                visible.chunked(2).forEachIndexed { row, pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        pair.forEachIndexed { col, m -> MemoryTile(m, row * 2 + col, Modifier.weight(1f)) { onIntent(MemoriesIntent.Opened(m.id)) } }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if (!uiState.isPro && uiState.lockedCount > 0) LockedNote(uiState.lockedCount) { onIntent(MemoriesIntent.UpgradeClicked) }
            }
        }
    }
}

@Composable
private fun RecapStrip(year: String, count: Int) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(AppColors.Action).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconView(AppIcon.Sparkle, size = 22.dp, tint = AppColors.OnAction)
        Text(
            tr("$year: حفظت $count فاتورة حلوة.", "$year: you saved $count nice receipts."),
            style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.OnAction, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp),
        )
    }
}

/** Canvas tile palette (bg, ink) + tilt, cycled by position. */
@Composable
private fun tileLook(i: Int): Triple<Color, Color, Float> = when (i % 4) {
    0 -> Triple(AppColors.Card, AppColors.Text, -2f)
    1 -> Triple(AppColors.Hero, AppColors.Action, 2f)
    2 -> Triple(AppColors.Peach, AppColors.OnPeach, 1f)
    else -> Triple(AppColors.Sky, Color(0xFF2B4C7E), -1f)
}

@Composable
private fun MemoryTile(m: ReceiptMemory, index: Int, modifier: Modifier, onClick: () -> Unit) {
    // Tile in the memory's own theme colours, with its first sticker / theme emoji.
    val t = m.theme
    val (fallbackBg, fallbackInk, tilt) = tileLook(index)
    val bg = t?.let { Color(it.paper) } ?: fallbackBg
    val ink = t?.let { Color(it.ink) } ?: fallbackInk
    Column(
        modifier.height(170.dp).rotate(tilt).clip(RoundedCornerShape(20.dp)).background(bg)
            .border(1.dp, AppColors.Border, RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val badge = m.style?.stickers?.firstOrNull() ?: t?.emojis?.firstOrNull()
        if (badge != null) Text(badge, fontSize = 22.sp) else AppIconView(AppIcon.Receipt, size = 22.dp, tint = t?.let { Color(it.accent) } ?: ink)
        Box(Modifier.fillMaxWidth(0.8f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = 0.15f)))
        Box(Modifier.fillMaxWidth(0.6f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = 0.15f)))
        Spacer(Modifier.weight(1f))
        Text(m.title ?: m.caption.ifBlank { tr("فاتورة", "Receipt") }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold))
        Text(m.createdAt.take(10), style = MaterialTheme.typography.bodySmall.copy(color = ink.copy(alpha = 0.7f), fontSize = 11.sp))
    }
}

@Composable
private fun LockedNote(count: Int, onRenew: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AppColors.Card).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIconView(AppIcon.Info, size = 20.dp, tint = AppColors.Text2)
            Text(tr("عندك $count ذكريات تانية محفوظة لما تجدد Pro.", "You have $count more memories saved for when you renew Pro."), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp))
        }
        PillButton(tr("جدّد Pro", "Renew Pro"), onRenew, Modifier.fillMaxWidth())
    }
}
