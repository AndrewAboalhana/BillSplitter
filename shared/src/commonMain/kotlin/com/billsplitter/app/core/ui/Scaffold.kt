/**
 * Scaffold
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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

val LocalAccountBadge = compositionLocalOf { AccountBadge(ready = true, text = tr("متبقي 3 من 3 مسحات النهارده", "3 of 3 scans left today")) }

/* ───────── Backdrop (flat cream / charcoal, no glows) ───────── */

@Composable
fun AppBackdrop(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(AppColors.Bg))
}

/* ───────── Screen frame (Figma screens: 20dp side padding, Title/L + Body/L header, pinned actions, optional TabBar) ───────── */

/** Opens a tab root (Home / Groups / History / Settings). Provided by AppRoot. */
val LocalTabAction = compositionLocalOf<(AppTab) -> Unit> { {} }

/**
 * Standard screen. [title]/[subtitle] are the Figma screen header; [bottomLabel] is the pinned primary pill, [onBack]
 * adds the secondary pill below it ([secondaryLabel]); [tab] shows the TabBar. Content column is capped at 560dp
 * (Figma "Responsive rules": tablets keep a centred column) and the body scrolls above the pinned actions.
 * [step] and [onSettings] are accepted for source compatibility; the new design has no stepper or header gear.
 */
@Composable
fun StepScaffold(
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    /** Small centred line under the top-bar title (e.g. the group's name). */
    titleCaption: String? = null,
    tab: AppTab? = null,
    step: Int? = null,
    onSettings: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    /** Visible back arrow at the top (points right in RTL). Used by screens that have no bottom back button. */
    topBack: (() -> Unit)? = null,
    secondaryLabel: String = tr("رجوع", "Back"),
    bottomLabel: String? = null,
    bottomEnabled: Boolean = true,
    onBottomClick: () -> Unit = {},
    /** Secondary bottom pill sits beside the main one (two equal columns, secondary first) instead of under it. */
    secondaryBeside: Boolean = false,
    /** Main bottom button in forest (canvas "اعمل الجروب") instead of lime. */
    bottomForest: Boolean = false,
    /** Optional 44dp action at the end of the top bar (e.g. invite circle); replaces the balancing spacer. */
    topAction: (@Composable () -> Unit)? = null,
    /** Custom pinned bottom bar (e.g. group "صوّر فاتورة" + "مصروف"); used instead of bottomLabel. */
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // A plain "Back" secondary action moves to the top bar; other secondary actions (OK, Remind…) stay as a bottom pill.
    val headerBack: (() -> Unit)? = topBack ?: onBack?.takeIf { secondaryLabel == tr("رجوع", "Back") }
    Box(modifier.fillMaxSize()) {
        AppBackdrop()
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(
                WindowInsets.safeDrawing.only(if (tab == null) WindowInsetsSides.Top + WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom else WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ),
        ) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.fillMaxSize().widthIn(max = 560.dp)) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (headerBack != null) {
                            // Canvas top bar: white back circle (start), centred title, balancing spacer (end).
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(44.dp).clip(CircleShape).background(AppColors.Card).clickable(onClick = headerBack),
                                    contentAlignment = Alignment.Center,
                                ) { AppIconView(AppIcon.ChevronLeft, Modifier.graphicsLayer(scaleX = -1f), size = 20.dp) }
                                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                    Text(title.orEmpty(), style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.fillMaxWidth())
                                    if (titleCaption != null) Text(titleCaption, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 12.sp), textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.fillMaxWidth())
                                }
                                if (topAction != null) topAction() else Box(Modifier.size(44.dp))
                            }
                            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2))
                        } else if (title != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold))
                                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2))
                            }
                        }
                        content()
                    }
                    if (bottomBar != null) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp, bottom = if (tab == null) 16.dp else 12.dp)) { bottomBar() }
                    } else if (bottomLabel != null || (onBack != null && headerBack !== onBack)) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp, bottom = if (tab == null) 16.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            if (secondaryBeside && bottomLabel != null && onBack != null && headerBack !== onBack) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    GhostButton(secondaryLabel, onBack, Modifier.weight(1f))
                                    GoldButton(bottomLabel, onBottomClick, Modifier.weight(1f), enabled = bottomEnabled)
                                }
                            } else {
                                if (bottomLabel != null) {
                                    if (bottomForest) PillButton(bottomLabel, onBottomClick, Modifier.fillMaxWidth(), style = PillStyle.Forest, enabled = bottomEnabled)
                                    else GoldButton(bottomLabel, onBottomClick, Modifier.fillMaxWidth(), enabled = bottomEnabled)
                                }
                                if (onBack != null && headerBack !== onBack) GhostButton(secondaryLabel, onBack, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp, start = 20.dp, end = 20.dp)) { data ->
                    Box(Modifier.fillMaxWidth()) { ToastPill(data.visuals.message) }
                }
            }
            if (tab != null) {
                val onTab = LocalTabAction.current
                AppTabBar(tab, onTab)
            }
        }
    }
}

/** Figma "Progress" block of the assign screen: caption + 8dp track with a primary bar. */
@Composable
fun StepProgress(label: String, fraction: Float, modifier: Modifier = Modifier) {
    // Canvas: 8dp track with a teal bar and the caption beside it.
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(AppColors.Border)) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(AppColors.Accent))
        }
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Preview
@Composable
private fun StepScaffoldPreview() {
    AppTheme {
        CompositionLocalProvider(LocalAccountBadge provides AccountBadge.SignedOut) {
            StepScaffold(remember { SnackbarHostState() }, title = tr("الأشخاص", "People"), onBack = {}, bottomLabel = tr("التالي", "Next"), onBottomClick = {}) {
                Hint(tr("أضف اسمك وأسماء أصحابك", "Add your name and your friends' names"))
            }
        }
    }
}
