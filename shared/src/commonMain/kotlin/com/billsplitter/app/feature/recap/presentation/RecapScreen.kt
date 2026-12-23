/**
 * RecapScreen — story shell of «قسمتك»: progress bars, label, close, tap to move (forward side follows the language), page art scaled
 * to the 390-wide canvas so every phone gets the same poster.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.platform.PlatformShare
import com.billsplitter.app.core.platform.toPngBytes
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.RecapColors
import com.billsplitter.app.core.ui.SplitLoader
import com.billsplitter.app.feature.profile.presentation.localDigits
import com.billsplitter.app.feature.recap.domain.model.Recap
import com.billsplitter.app.feature.recap.domain.model.RecapPage
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RecapScreen(onNavigateBack: () -> Unit, onNavigateToPro: () -> Unit, viewModel: RecapViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val layer = rememberGraphicsLayer()
    val share = koinInject<PlatformShare>()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { viewModel.onIntent(RecapIntent.Load) }
    CollectEffects(viewModel.effect) { e ->
        when (e) {
            RecapUiEffect.Navigation.NavigateBack -> onNavigateBack()
            RecapUiEffect.Navigation.ToPro -> onNavigateToPro()
            is RecapUiEffect.Ui.ShareStory -> scope.launch {
                val png = runCatching { layer.toImageBitmap().toPngBytes() }.getOrNull()
                if (png != null) share.shareImage(png, e.text) else share.shareText(e.text)
            }
        }
    }
    RecapShell(uiState, layer, viewModel::onIntent)
}

private data class Ground(val color: Color, val ink: Color, val bottom: Color = color)

private fun groundOf(p: RecapPage): Ground = when (p) {
    RecapPage.YearIntro -> Ground(RecapColors.Lime, RecapColors.Forest)
    RecapPage.YearPie -> Ground(RecapColors.Orange, RecapColors.Ink)
    RecapPage.YearPartner -> Ground(RecapColors.Lilac, RecapColors.Ink)
    RecapPage.YearPlace -> Ground(RecapColors.Paper, RecapColors.Forest, bottom = RecapColors.Forest)
    RecapPage.YearPersona, RecapPage.YearShare -> Ground(RecapColors.Forest, RecapColors.Paper)
    RecapPage.Month -> Ground(RecapColors.Sky, RecapColors.Ink)
    else -> Ground(RecapColors.Night, RecapColors.Paper)
}

/**
 * One surface for the whole story. The ground, the bars and the close button are never rebuilt: only the page content
 * swaps on top while the ground colour morphs, so the app's own background can't flash through between pages.
 */
@Composable
internal fun RecapShell(uiState: RecapUiState, layer: GraphicsLayer, onIntent: (RecapIntent) -> Unit) {
    val target = uiState.pages.getOrNull(uiState.page)?.let(::groundOf) ?: Ground(RecapColors.Night, RecapColors.Paper)
    val color by animateColorAsState(target.color, tween(MORPH_MS), label = "ground")
    val bottom by animateColorAsState(target.bottom, tween(MORPH_MS), label = "bottom")
    val ink by animateColorAsState(target.ink, tween(MORPH_MS), label = "ink")
    Box(Modifier.fillMaxSize().drawBehind { drawRect(color) }) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsBottomHeight(WindowInsets.safeDrawing).drawBehind { drawRect(bottom) })
        AnimatedContent(
            targetState = uiState,
            contentKey = { it.pages.isNotEmpty() },
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) using SizeTransform(clip = false) },
            label = "recap",
        ) { s ->
            val r = s.recap
            if (r == null || s.pages.isEmpty()) NotReady(s, onIntent) else Story(r, s, ink, layer, onIntent)
        }
    }
}

private const val MORPH_MS = 420

@Composable
private fun Story(r: Recap, uiState: RecapUiState, ink: Color, layer: GraphicsLayer, onIntent: (RecapIntent) -> Unit) {
    val foil = rememberLoop(9000)
    val current = uiState.page.coerceIn(uiState.pages.indices)
    BoxWithConstraints(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).pointerInput(uiState.pages.size) {
            // Forward is the left side in Arabic, the right side in English. Buttons on top consume their own taps.
            detectTapGestures { o ->
                val fromStart = if (I18n.isRtl) size.width - o.x else o.x
                onIntent(if (fromStart > size.width * 0.36f) RecapIntent.Next else RecapIntent.Previous)
            }
        }.semantics {
            onClick(tr("الصفحة الجاية", "Next page")) { onIntent(RecapIntent.Next); true }
        },
        contentAlignment = Alignment.TopCenter,
    ) {
        // The board is 390 units wide and needs at least 810 units of height.
        val unit = minOf(constraints.maxWidth / 390f, constraints.maxHeight / 810f)
        CompositionLocalProvider(LocalDensity provides Density(unit, 1f)) {
            Box(Modifier.width(390.dp).fillMaxHeight()) {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        // The new page comes from the side you tapped; the old one leaves first so words never overlap.
                        val dir = (if (I18n.isRtl) -1 else 1) * (if (targetState >= initialState) 1 else -1)
                        (fadeIn(tween(280, delayMillis = 110)) + slideInHorizontally(tween(MORPH_MS, easing = FastOutSlowInEasing)) { it / 7 * dir }) togetherWith
                            (fadeOut(tween(130)) + slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 9 * dir }) using SizeTransform(clip = false)
                    },
                    label = "page",
                ) { index ->
                    Box(Modifier.fillMaxSize()) { PageContent(uiState.pages[index.coerceIn(uiState.pages.indices)], r, uiState, foil, layer, onIntent) }
                }
                Chrome(r, current, uiState.pages.size, ink, foil) { onIntent(RecapIntent.CloseClicked) }
            }
        }
    }
}

@Composable
private fun BoxScope.PageContent(page: RecapPage, r: Recap, uiState: RecapUiState, foil: State<Float>, layer: GraphicsLayer, onIntent: (RecapIntent) -> Unit) {
    when (page) {
        RecapPage.YearIntro -> YearIntroPage(r, onIntent)
        RecapPage.YearPie -> YearPiePage(r)
        RecapPage.YearPartner -> YearPartnerPage(r)
        RecapPage.YearPlace -> YearPlacePage(r)
        RecapPage.YearPersona -> YearPersonaPage(r)
        RecapPage.YearShare -> YearSharePage(r, foil, layer, onIntent)
        RecapPage.ProIntro -> ProIntroPage(r, foil, onIntent)
        RecapPage.ProDays -> ProDaysPage(r)
        RecapPage.ProMoney -> ProMoneyPage(r, foil)
        RecapPage.ProCard -> ProCardPage(r, foil)
        RecapPage.ProTable -> ProTablePage(r)
        RecapPage.ProShare -> ProSharePage(r, uiState.finish, foil, layer, onIntent)
        RecapPage.Month -> MonthPage(r, layer, onIntent)
        RecapPage.ProMonth -> ProMonthPage(r, foil)
        RecapPage.ProAlbum -> ProAlbumPage(r, foil, layer, onIntent)
    }
}

@Composable
private fun Chrome(r: Recap, page: Int, count: Int, ink: Color, foil: State<Float>, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(count) { k ->
                val f by animateFloatAsState(if (k <= page) 1f else 0f, tween(400), label = "bar")
                Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(ink.copy(alpha = 0.25f))) {
                    Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(ink))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BoardText(RecapCopy.label(r), 14f, ink)
            if (r.isPro) Box(Modifier.clip(CircleShape).foil(foil).padding(horizontal = 10.dp, vertical = 3.dp)) { BoardText("PRO", 11f, RecapColors.Forest) }
            Spacer(Modifier.weight(1f))
            Box(Modifier.offset(x = 12.dp)) { CloseButton(ink, onClose) }
        }
    }
}

@Composable
private fun CloseButton(ink: Color, onClose: () -> Unit) {
    val label = tr("قفل", "Close")
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClose).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { AppIconView(AppIcon.Close, size = 22.dp, tint = ink) }
}

/** Loading, an error, or a period with too few bills. */
@Composable
private fun NotReady(uiState: RecapUiState, onIntent: (RecapIntent) -> Unit) {
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp)) {
        Box(Modifier.align(Alignment.TopEnd)) { CloseButton(RecapColors.Paper) { onIntent(RecapIntent.CloseClicked) } }
        Column(Modifier.align(Alignment.Center).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val r = uiState.recap
            when {
                uiState.errorMessage != null -> {
                    BoardText(uiState.errorMessage, 17f, RecapColors.Paper, weight = FontWeight.SemiBold, align = TextAlign.Center)
                    BoardButton(tr("جرّب تاني", "Try again"), RecapColors.Lime, RecapColors.Forest) { onIntent(RecapIntent.Load) }
                }
                r != null -> {
                    val need = r.minBills - r.bills
                    BoardText(tr("فاضل ${RecapCopy.bills(need)} وقسمتك تجهز", "${RecapCopy.bills(need)} to go and your Split is ready"), 24f, RecapColors.Paper, align = TextAlign.Center)
                    BoardText(tr("عندك ${localDigits(r.bills)} من ${localDigits(r.minBills)} لحد دلوقتي.", "You have ${r.bills} of ${r.minBills} so far."), 15f, RecapColors.NightText, weight = FontWeight.Normal, align = TextAlign.Center)
                }
                else -> SplitLoader(tr("بنجمّع سنتك...", "Putting it together..."))
            }
        }
    }
}
