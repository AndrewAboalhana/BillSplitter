package com.billsplitter.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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

/* ───────── Backdrop (web body::before glows + #stars) ───────── */

@Composable
fun AppBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        drawRect(AppColors.Bg)
        drawCircle(
            brush = Brush.radialGradient(listOf(AppColors.Gold.copy(alpha = 0.10f), Color.Transparent), center = Offset(size.width * 0.05f, size.height * 0.04f), radius = size.width * 0.95f),
            radius = size.width * 0.95f,
            center = Offset(size.width * 0.05f, size.height * 0.04f),
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(AppColors.PurpleDeep.copy(alpha = 0.10f), Color.Transparent), center = Offset(size.width * 0.95f, size.height * 0.95f), radius = size.width * 0.95f),
            radius = size.width * 0.95f,
            center = Offset(size.width * 0.95f, size.height * 0.95f),
        )
        for (i in 0 until 24) {
            val x = ((i * 97 + 31) % 380) / 380f * size.width
            val y = ((i * 173 + 57) % 820) / 820f * size.height
            drawCircle(Color.White.copy(alpha = 0.12f + (i % 4) * 0.1f), radius = (if (i % 3 == 0) 1f else 0.75f).dp.toPx(), center = Offset(x, y))
        }
    }
}

/* ───────── Header (Figma "AppHeader") ───────── */

@Composable
fun AppHeader(badge: AccountBadge, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp), verticalAlignment = Alignment.Top) {
        Spacer(Modifier.width(36.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "قسّم الحساب 🧾",
                style = MaterialTheme.typography.headlineMedium.copy(brush = AppColors.GoldGradient),
                textAlign = TextAlign.Center,
            )
            Text("ارفع أي فاتورة وقسّمها على الجماعة", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(5.dp))
            AccountBadgePill(badge)
        }
        CircleIconButton("⚙️", onSettings)
    }
}

@Composable
private fun AccountBadgePill(badge: AccountBadge) {
    val c = if (badge.ready) AppColors.Green else AppColors.Red
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.clip(shape).background(c.copy(alpha = 0.06f)).border(BorderStroke(1.dp, c.copy(alpha = 0.25f)), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(if (badge.ready) "✅" else "⚠️", fontSize = 11.sp)
        Text(badge.text, style = MaterialTheme.typography.labelMedium.copy(color = c))
    }
}

/* ───────── Stepper (Figma "Stepper", web .steps) ───────── */

private val stepIcons = listOf("📷" to "الفاتورة", "👥" to "الأشخاص", "🍽️" to "التوزيع", "💰" to "الحساب")

@Composable
fun Stepper(step: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Top) {
        stepIcons.forEachIndexed { i, (icon, label) ->
            val state = when { i < step -> StepState.Done; i == step -> StepState.Active; else -> StepState.Idle }
            StepDot(icon, label, state)
            if (i < stepIcons.lastIndex) {
                Box(Modifier.width(32.dp).padding(top = 16.dp).height(1.5.dp).background(if (i < step) AppColors.Green else AppColors.Border))
            }
        }
    }
}

private enum class StepState { Idle, Active, Done }

@Composable
private fun StepDot(icon: String, label: String, state: StepState) {
    val ring = when (state) { StepState.Idle -> AppColors.Border2; StepState.Active -> AppColors.Gold; StepState.Done -> AppColors.Green }
    val fill = when (state) { StepState.Idle -> AppColors.Bg3; StepState.Active -> AppColors.Gold; StepState.Done -> AppColors.Green.copy(alpha = 0.12f) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val size = if (state == StepState.Active) 35.dp else 32.dp
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(size)
                    .then(if (state == StepState.Active) Modifier.shadow(10.dp, CircleShape, ambientColor = AppColors.Gold, spotColor = AppColors.Gold) else Modifier)
                    .clip(CircleShape).background(fill).border(BorderStroke(2.dp, ring), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(icon, fontSize = 14.sp) }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                color = when (state) { StepState.Idle -> AppColors.Text2; StepState.Active -> AppColors.Gold; StepState.Done -> AppColors.Green },
            ),
        )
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
            .padding(start = 15.dp, end = 15.dp, top = 12.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onBack != null) GhostButton("← رجوع", onBack, Modifier.width(95.dp))
        if (nextLabel != null) GoldButton(nextLabel, onNext, Modifier.weight(1f), enabled = nextEnabled)
    }
}

/* ───────── Screen frame ───────── */

/**
 * Standard screen: starry backdrop, [AppHeader], optional [Stepper], scrolling body, pinned [BottomNav], snackbar.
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
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 15.dp, end = 15.dp, top = 14.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    content = content,
                )
                if (bottomLabel != null || onBack != null) BottomNav(bottomLabel, onBottomClick, bottomEnabled, onBack)
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp)) { data ->
                Snackbar(snackbarData = data, containerColor = AppColors.Bg3, contentColor = AppColors.Text, shape = RoundedCornerShape(12.dp))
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
