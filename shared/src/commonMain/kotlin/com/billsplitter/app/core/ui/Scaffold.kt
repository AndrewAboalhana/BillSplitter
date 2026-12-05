package com.billsplitter.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.feature.settings.presentation.AccountBadge
import androidx.compose.ui.tooling.preview.Preview

/** Provided once in AppRoot from the settings; previews use the "ready" default. */
/** Opens the account screen from the header gear. Provided by AppRoot so screens don't each need the callback. */
val LocalSettingsAction = compositionLocalOf<() -> Unit> { {} }

val LocalAccountBadge = compositionLocalOf { AccountBadge(ready = true, text = "متبقي 5 من 5 مسحات النهارده") }

/* ───────── Backdrop (flat cream / charcoal, no glows) ───────── */

@Composable
fun AppBackdrop(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(AppColors.Bg))
}

/* ───────── Header: logo + wordmark, account pill, settings ───────── */

@Composable
fun AppHeader(badge: AccountBadge, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        AppLogo(40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("قسّم الحساب", style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
            AccountBadgePill(badge)
        }
        CircleIconButton("⚙", onSettings, size = 44)
    }
}

@Composable
private fun AccountBadgePill(badge: AccountBadge) {
    val c = if (badge.ready) AppColors.Green else AppColors.Red
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c))
        Text(badge.text, style = MaterialTheme.typography.labelMedium.copy(color = AppColors.Text2))
    }
}

/* ───────── Progress (replaces the 4-circle stepper): "الخطوة 2 من 4" + bar ───────── */

private val stepNames = listOf("الفاتورة", "الأشخاص", "التوزيع", "الحساب")

@Composable
fun Stepper(step: Int, modifier: Modifier = Modifier) {
    val total = stepNames.size
    Column(modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("الخطوة ${step + 1} من $total", style = MaterialTheme.typography.bodySmall)
            Text(stepNames.getOrElse(step) { "" }, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text))
        }
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(AppColors.Border)) {
            Box(Modifier.fillMaxWidth((step + 1) / total.toFloat()).height(8.dp).clip(RoundedCornerShape(4.dp)).background(AppColors.Gold))
        }
    }
}

/* ───────── Bottom nav (Figma "BottomNav", web .bnav) ───────── */

@Composable
fun BottomNav(
    nextLabel: String?,
    onNext: () -> Unit,
    nextEnabled: Boolean = true,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Transparent, 0.45f to AppColors.Bg))
            .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (onBack != null) GhostButton("رجوع", onBack, Modifier.width(104.dp))
        if (nextLabel != null) GoldButton(nextLabel, onNext, Modifier.weight(1f), enabled = nextEnabled)
    }
}

/* ───────── Screen frame ───────── */

/**
 * Standard screen: flat backdrop, [AppHeader], optional [Stepper], scrolling body, pinned [BottomNav], snackbar.
 * Every step screen uses this, so a rebrand touches one file.
 */
@Composable
fun StepScaffold(
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    step: Int? = null,
    onSettings: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    bottomLabel: String? = null,
    bottomEnabled: Boolean = true,
    onBottomClick: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        AppBackdrop()
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.fillMaxSize().widthIn(max = 460.dp)) {
                AppHeader(LocalAccountBadge.current, onSettings ?: LocalSettingsAction.current)
                if (step != null) Stepper(step)
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content,
                )
                if (bottomLabel != null || onBack != null) BottomNav(bottomLabel, onBottomClick, bottomEnabled, onBack)
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp)) { data ->
                Snackbar(snackbarData = data, containerColor = AppColors.Hero, contentColor = AppColors.OnHero, shape = RoundedCornerShape(18.dp))
            }
        }
    }
}

@Preview
@Composable
private fun StepScaffoldPreview() {
    AppTheme {
        CompositionLocalProvider(LocalAccountBadge provides AccountBadge.SignedOut) {
            StepScaffold(remember { SnackbarHostState() }, step = 1, onBack = {}, bottomLabel = "التالي →", onBottomClick = {}) {
                SecTitle("👥 من في الجماعة؟")
                Hint("💡 أضف اسمك وأسماء أصحابك")
            }
        }
    }
}
