/**
 * ShoppingScreen — «هات معاك» (design sheet "shopping", boards 1–11): the picture grid, the list by place, and shopping mode.
 *
 * The sheets live in ShoppingSheets.kt. All three views are one screen, so nothing reloads when moving between them.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.shopping

import com.billsplitter.app.feature.household.domain.model.thingsLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.platform.PlatformBackHandler
import com.billsplitter.app.core.platform.compressToJpeg
import com.billsplitter.app.core.platform.rememberSpeechInput
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.SkeletonBox
import com.billsplitter.app.feature.household.domain.model.ShopItem
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.ShopSection
import com.billsplitter.app.feature.household.domain.model.label
import com.billsplitter.app.feature.household.presentation.CheckCircle
import com.billsplitter.app.feature.household.presentation.Cta
import com.billsplitter.app.feature.household.presentation.CtaKind
import com.billsplitter.app.feature.household.presentation.FaceView
import com.billsplitter.app.feature.household.presentation.GridTile
import com.billsplitter.app.feature.household.presentation.Head
import com.billsplitter.app.feature.household.presentation.HomeBar
import com.billsplitter.app.feature.household.presentation.HomeCard
import com.billsplitter.app.feature.household.presentation.HomeChip
import com.billsplitter.app.feature.household.presentation.HomeField
import com.billsplitter.app.feature.household.presentation.HomeIntro
import com.billsplitter.app.feature.household.presentation.HomeScaffold
import com.billsplitter.app.feature.household.presentation.HomeTab
import com.billsplitter.app.feature.household.presentation.HomeTabs
import com.billsplitter.app.feature.household.presentation.HomeTabsInfo
import com.billsplitter.app.feature.household.presentation.HomeTabsIntent
import com.billsplitter.app.feature.household.presentation.HomeTabsViewModel
import com.billsplitter.app.feature.household.presentation.Line
import com.billsplitter.app.feature.household.presentation.PictureTile
import com.billsplitter.app.feature.household.presentation.PictureView
import com.billsplitter.app.feature.household.presentation.ProgressLine
import com.billsplitter.app.feature.household.presentation.QuickButton
import com.billsplitter.app.feature.household.presentation.RoundButton
import com.billsplitter.app.feature.household.presentation.TileGrid
import com.billsplitter.app.feature.household.presentation.strong
import com.billsplitter.app.feature.household.presentation.sub
import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel

/** Someone else may be adding right now: read the list again this often while it is open. */
private const val POLL = 25_000L

@Composable
fun ShoppingScreen(onNavigateBack: () -> Unit, onSelectTab: (HomeTab) -> Unit) {
    val viewModel: ShoppingViewModel = koinViewModel()
    val tabs: HomeTabsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tabsState by tabs.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val onPhoto: (PlatformFile?) -> Unit = { file ->
        if (file != null) scope.launch {
            // small on purpose: it is a tile picture, and the server refuses big ones
            withContext(Dispatchers.Default) { runCatching { compressToJpeg(file.readBytes(), maxSide = 256, quality = 70) }.getOrNull() }?.let { viewModel.onIntent(ShoppingIntent.PhotoPicked(it)) }
        }
    }
    val picker = rememberFilePickerLauncher(type = FileKitType.Image) { onPhoto(it) }
    val camera = rememberCameraPickerLauncher { onPhoto(it) }
    val listen = rememberSpeechInput(I18n.lang == AppLanguage.Ar) { viewModel.onIntent(ShoppingIntent.Heard(it)) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            ShoppingUiEffect.Navigation.NavigateBack -> onNavigateBack()
            ShoppingUiEffect.Ui.TakePhoto -> camera.launch()
            ShoppingUiEffect.Ui.PickPhoto -> picker.launch()
            ShoppingUiEffect.Ui.Listen -> listen?.invoke()
        }
    }
    LifecycleResumeEffect(Unit) {
        tabs.onIntent(HomeTabsIntent.Refresh)
        val job = scope.launch { while (true) { viewModel.onIntent(ShoppingIntent.Refresh); delay(POLL) } }
        onPauseOrDispose { job.cancel(); viewModel.onIntent(ShoppingIntent.Hidden) }
    }
    PlatformBackHandler(enabled = true) { viewModel.onIntent(ShoppingIntent.BackClicked) }
    ShoppingContent(uiState, tabsState.info ?: HomeTabsInfo(shopping = true, bills = false), onSelectTab, viewModel::onIntent)
    ShoppingSheets(if (listen == null) uiState.copy(voiceEnabled = false) else uiState, viewModel::onIntent)
}

@Composable
internal fun ShoppingContent(uiState: ShoppingUiState, tabs: HomeTabsInfo, onSelectTab: (HomeTab) -> Unit, onIntent: (ShoppingIntent) -> Unit) {
    val list = uiState.list
    val back = { onIntent(ShoppingIntent.BackClicked) }; val toastClick = { onIntent(ShoppingIntent.ToastClicked) }
    when {
        list == null || uiState.catalog == null -> HomeScaffold(list?.name.orEmpty(), back, uiState.toast, toastClick) {
            if (uiState.errorMessage != null) {
                Spacer(Modifier.height(24.dp)); EmptyState(AppIcon.WifiOff, tr("مش قادر أفتح الليستة", "Can't open the list"), uiState.errorMessage)
                Cta(tr("جرّب تاني", "Try again"), { onIntent(ShoppingIntent.Refresh) }, Modifier.fillMaxWidth().padding(top = 16.dp), CtaKind.Soft)
            } else Loading()
        }
        !list.isHome -> HomeScaffold(list.name, back, uiState.toast, toastClick, list.people.map { it.face() }) {
            HomeIntro(listOf("baladi-bread", "tomatoes", "eggs", "milk").map(uiState::picture), tabs.shopping, tabs.bills, list.writable, uiState.isBusy) { onIntent(ShoppingIntent.TurnOnClicked) }
        }
        uiState.view == ShopView.List -> ListView(uiState, onIntent, back, toastClick)
        uiState.view == ShopView.Trip && list.myTrip != null -> TripView(uiState, onIntent, back, toastClick)
        else -> GridView(uiState, tabs, onSelectTab, onIntent, back, toastClick)
    }
}

@Composable
private fun Loading() {
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SkeletonBox(height = 52.dp, radius = 26.dp); SkeletonBox(height = 50.dp, radius = 20.dp)
        repeat(4) { Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) { repeat(3) { SkeletonBox(height = 102.dp, radius = 24.dp, modifier = Modifier.weight(1f)) } } }
    }
}

/* ───────── 1, 2, 4: pictures ───────── */

@Composable
private fun GridView(s: ShoppingUiState, tabs: HomeTabsInfo, onSelectTab: (HomeTab) -> Unit, onIntent: (ShoppingIntent) -> Unit, onBack: () -> Unit, onToast: () -> Unit) {
    val list = s.list ?: return; val focus = LocalFocusManager.current
    val quick = s.quick?.let { list.onList(it) }
    HomeScaffold(
        list.name, onBack, s.toast, onToast, list.people.map { it.face() }, scrollKey = s.section, barSpace = if (quick != null) 260.dp else 110.dp,
        bar = when { quick != null -> ({ QuickPanel(s, quick, onIntent) }); s.open.isNotEmpty() -> ({ ListBar(s) { onIntent(ShoppingIntent.ListClicked) } }); else -> null },
    ) {
        HomeTabs(tabs.copy(shopCount = s.open.size), HomeTab.Shopping, onSelectTab, Modifier.padding(top = 14.dp))
        list.trips.firstOrNull()?.let { t ->
            HomeCard(Modifier.padding(top = 12.dp), onClick = if (t.isMine) ({ onIntent(ShoppingIntent.TripOpened) }) else null, v = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val p = list.person(t.userId); if (p != null && !t.isMine) FaceView(p.face(), 38.dp) else AppIconView(AppIcon.Bag, size = 24.dp)
                    Column(Modifier.weight(1f)) {
                        Text(if (t.isMine) tr("إنت بتشتري دلوقتي", "You're shopping now") else tr("${p?.name.orEmpty()} بيشتري دلوقتي", "${p?.name.orEmpty()} is shopping now"), style = strong())
                        Text(if (t.isMine) t.places.joinToString(tr("، ", ", ")) { it.label() } else tr("لو ناقصك حاجة ضيفها", "Add anything you need"), style = sub(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (t.isMine) AppIconView(AppIcon.ChevronLeft, size = 18.dp, tint = AppColors.Text2)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeField(s.query, { onIntent(ShoppingIntent.QueryChanged(it)) }, tr("دوّر على أي حاجة", "Search anything"), Modifier.weight(1f), leading = AppIcon.Search)
            if (list.writable) RoundButton(AppIcon.Pencil, tr("اكتب الليستة كلام", "Write the list"), { onIntent(ShoppingIntent.WriteClicked) }, size = 50.dp, radius = 20.dp)
        }
        if (s.due.isNotEmpty() && s.query.isEmpty() && s.section == null && list.writable) DueCard(s, onIntent)
        // full-bleed row: the chips scroll under the screen edges
        val chips = rememberScrollState()
        Row(Modifier.padding(top = 12.dp).fullBleed().horizontalScroll(chips).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeChip(tr("بنطلبها كتير", "Usuals"), s.section == null && s.query.isEmpty()) { onIntent(ShoppingIntent.SectionPicked(null)) }
            ShopSection.entries.forEach { sec -> HomeChip(sec.label(), s.section == sec && s.query.isEmpty()) { onIntent(ShoppingIntent.SectionPicked(sec)) } }
        }
        if (s.sentence.isNotEmpty()) Cta(tr("ضيف: ", "Add: ") + s.sentence.joinToString(tr("، ", ", ")) { p -> p.key?.let { s.item(it)?.name } ?: p.text }, { focus.clearFocus(); onIntent(ShoppingIntent.SentenceAdded) }, Modifier.fillMaxWidth().padding(top = 14.dp), CtaKind.Lime)
        TileGrid(s.shelf, Modifier.padding(top = 18.dp)) { i, m -> GridTile(i.name, s.picture(i.key), m, list.onList(i.key)?.quantity?.label(short = true)) { focus.clearFocus(); onIntent(ShoppingIntent.TileClicked(i.key)) } }
        if (s.query.isNotBlank() && s.sentence.isEmpty() && list.writable) HomeCard(Modifier.padding(top = 14.dp), onClick = { focus.clearFocus(); onIntent(ShoppingIntent.NewItemClicked) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.clip(androidx.compose.foundation.shape.CircleShape).background(AppColors.Action).padding(6.dp)) { AppIconView(AppIcon.Plus, size = 18.dp, tint = AppColors.OnAction) }
                Column(Modifier.weight(1f)) { Text(tr("ضيف «${s.query.trim()}»", "Add “${s.query.trim()}”"), style = strong(), maxLines = 1, overflow = TextOverflow.Ellipsis); Text(tr("صنف جديد بصورته", "As a new item with a photo"), style = sub()) }
            }
        }
        if (s.query.isBlank() && s.section == null) Text(tr("${s.catalog?.items?.size ?: 0} صنف في الأقسام فوق", "${s.catalog?.items?.size ?: 0} items in the sections above"), style = sub(), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 18.dp))
    }
}

/** Lets a row use the whole width inside the 20dp screen padding. */
private fun Modifier.fullBleed(): Modifier = layout { measurable, constraints ->
    val extra = 40.dp.roundToPx(); val w = constraints.maxWidth + extra
    val p = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
    layout(constraints.maxWidth, p.height) { p.place(-extra / 2, 0) }
}

/** "Probably run out": from what this home buys and how often. */
@Composable
private fun DueCard(s: ShoppingUiState, onIntent: (ShoppingIntent) -> Unit) {
    HomeCard(Modifier.padding(top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row { s.due.take(3).forEach { PictureView(s.picture(it.key), 30.dp) } }
            Column(Modifier.weight(1f)) { Text(tr("غالباً خلصوا", "Probably run out"), style = strong(15)); Text(s.due.joinToString(tr("، ", ", ")) { it.name }, style = sub(), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeChip(tr("ضيفهم", "Add them"), lime = true) { onIntent(ShoppingIntent.DueAnswered(false)) }
            HomeChip(tr("لسه عندنا", "We still have them")) { onIntent(ShoppingIntent.DueAnswered(true)) }
        }
    }
}

/** Dark pill over the grid: last pictures + how many → the list. */
@Composable
private fun ListBar(s: ShoppingUiState, onClick: () -> Unit) {
    HomeBar {
        val shape = RoundedCornerShape(20.dp)
        Row(
            Modifier.fillMaxWidth().shadow(12.dp, shape).clip(shape).background(AppColors.Strong).clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) { s.open.takeLast(3).forEach { PictureView(s.picture(it.key), 32.dp) } }
            Text(tr("${thingsLabel(s.open.size)} في الليستة", "${thingsLabel(s.open.size)} on the list"), style = strong().copy(color = AppColors.OnStrong), modifier = Modifier.weight(1f))
            AppIconView(AppIcon.ChevronLeft, size = 20.dp, tint = AppColors.OnStrong)
        }
    }
}

/** Opens under the thumb after a tap: four usual amounts, delete, details. */
@Composable
private fun QuickPanel(s: ShoppingUiState, i: ShopItem, onIntent: (ShoppingIntent) -> Unit) {
    val measure = s.item(i.key)?.measure ?: return; val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    Column(Modifier.fillMaxWidth().shadow(24.dp, shape).clip(shape).background(AppColors.Bg2).clickable(enabled = false) {}.padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PictureView(s.picture(i.key), 46.dp)
            Column(Modifier.weight(1f)) { Text(i.name, style = strong(18), maxLines = 1, overflow = TextOverflow.Ellipsis); Text(i.quantity.label(), style = sub()) }
            RoundButton(AppIcon.Trash, tr("شيلها", "Remove"), { onIntent(ShoppingIntent.Removed(i.key)) })
            Text(tr("تفاصيل", "Details"), style = strong().copy(color = AppColors.Select), modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onIntent(ShoppingIntent.DetailsClicked(i.key)) }.padding(horizontal = 6.dp, vertical = 10.dp))
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            measure.quickFor(i.quantity.unit).forEach { v -> QuickButton(i.quantity.copy(amount = v).label(short = true), kotlin.math.abs(v - i.quantity.amount) < 1e-6, Modifier.weight(1f)) { onIntent(ShoppingIntent.AmountPicked(i.key, v)) } }
        }
        Cta(tr("تمام", "OK"), { onIntent(ShoppingIntent.QuickClosed) }, Modifier.fillMaxWidth().padding(top = 12.dp))
    }
}

/* ───────── 7: the list by place ───────── */

@Composable
private fun ListView(s: ShoppingUiState, onIntent: (ShoppingIntent) -> Unit, onBack: () -> Unit, onToast: () -> Unit) {
    val list = s.list ?: return
    HomeScaffold(
        if (s.open.isEmpty()) tr("الليستة", "The list") else thingsLabel(s.open.size), onBack, s.toast, onToast, scrollKey = "list",
        bar = if (!list.writable) null else ({ HomeBar { Cta(if (list.myTrip != null) tr("كمّل الشرا", "Keep shopping") else tr("أنا نازل أشتري", "I'm going shopping"), { onIntent(ShoppingIntent.GoShoppingClicked) }, Modifier.weight(1f), CtaKind.Lime, AppIcon.Bag, enabled = s.open.isNotEmpty() || list.myTrip != null) } }),
    ) {
        if (s.open.isEmpty()) Text(tr("الليستة فاضية. ضيف أول حاجة", "The list is empty. Add something"), style = sub(16), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 80.dp))
        ByPlace(s.open) { place, items ->
            Head(place.label(), "${items.size}")
            HomeCard(h = 14.dp, v = 4.dp) { items.forEachIndexed { n, i -> if (n > 0) Line(); ListRow(s, i, onIntent) } }
        }
    }
}

@Composable
private fun ByPlace(items: List<ShopItem>, block: @Composable (ShopPlace, List<ShopItem>) -> Unit) { val by = items.groupBy { it.place }; ShopPlace.entries.forEach { p -> by[p]?.let { block(p, it) } } }

@Composable
private fun ListRow(s: ShoppingUiState, i: ShopItem, onIntent: (ShoppingIntent) -> Unit) {
    val list = s.list ?: return; val by = list.person(i.addedBy); val claimed = list.person(i.claimedBy); val mine = i.addedBy == list.me
    Column(Modifier.fillMaxWidth().clickable(enabled = list.writable, role = Role.Button) { onIntent(ShoppingIntent.DetailsClicked(i.key)) }.padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PictureTile(s.picture(i.key), 48.dp)
            Column(Modifier.weight(1f)) {
                NameLine(i)
                Text(amountLine(i), style = sub(), maxLines = 2)
                if (claimed != null) Text(if (claimed.isMe) tr("إنت هتجيبها", "You're getting it") else tr("${claimed.name} هيجيبها", "${claimed.name} is getting it"), style = sub().copy(color = AppColors.Select, fontWeight = FontWeight.SemiBold))
            }
            if (i.urgent && list.writable && (claimed?.isMe == true || (claimed == null && !mine))) HomeChip(if (claimed != null) tr("مش هقدر", "I can't") else tr("هجيبها", "I'll get it"), lime = claimed == null) { onIntent(ShoppingIntent.ClaimToggled(i.id)) }
            if (by != null) FaceView(by.face(), 26.dp)
        }
        Asked(s, i, onIntent)
    }
}

/** "Can't find it, is this OK?" — whoever wanted it answers right here. */
@Composable
private fun Asked(s: ShoppingUiState, i: ShopItem, onIntent: (ShoppingIntent) -> Unit) {
    val offer = i.askedWith ?: return; val list = s.list ?: return
    if (i.askedBy == list.me) { Text(tr("سألنا: ينفع ${offer.name}؟", "Asked: is ${offer.name} OK?"), style = sub().copy(color = AppColors.Select), modifier = Modifier.padding(top = 6.dp)); return }
    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PictureView(s.picture(offer.key), 30.dp)
        Text(tr("مش لاقيينها. ينفع ${offer.name}؟", "Can't find it. Is ${offer.name} OK?"), style = sub(14).copy(color = AppColors.Text), modifier = Modifier.weight(1f))
        HomeChip(tr("ماشي", "Yes"), lime = true) { onIntent(ShoppingIntent.SwapAnswered(i.id, true)) }
        HomeChip(tr("لأ", "No")) { onIntent(ShoppingIntent.SwapAnswered(i.id, false)) }
    }
}

@Composable
private fun NameLine(i: ShopItem, size: Int = 16) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(i.name, style = strong(size).let { if (i.got) it.copy(textDecoration = TextDecoration.LineThrough) else it }, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (i.urgent && !i.got) Text(tr("ضروري", "Urgent"), style = sub(12).copy(color = AppColors.Red, fontWeight = FontWeight.SemiBold))
    }
}

private fun amountLine(i: ShopItem) = i.quantity.label() + if (i.note.isNotBlank()) tr("، ", ", ") + i.note else ""

/* ───────── 9: shopping mode ───────── */

@Composable
private fun ColumnScope.TripRows(s: ShoppingUiState, items: List<ShopItem>, onIntent: (ShoppingIntent) -> Unit) {
    items.sortedBy { it.got }.forEachIndexed { n, i ->
        if (n > 0) Line()
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Checkbox) { onIntent(ShoppingIntent.GotToggled(i.id)) }.alpha(if (i.got) 0.45f else 1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PictureTile(s.picture(i.key), 56.dp)
                    Column(Modifier.weight(1f)) { NameLine(i, 17); Text(amountLine(i), style = sub(14).let { if (i.got) it.copy(textDecoration = TextDecoration.LineThrough) else it }, maxLines = 2) }
                }
                if (!i.got && i.askedWith == null) Text(tr("مش لاقي", "Can't find"), style = sub(), modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onIntent(ShoppingIntent.MissingClicked(i.id)) }.padding(horizontal = 6.dp, vertical = 12.dp))
                Box(Modifier.clip(androidx.compose.foundation.shape.CircleShape).clickable(role = Role.Checkbox) { onIntent(ShoppingIntent.GotToggled(i.id)) }.semantics { contentDescription = tr("جبتها", "Got it") }.padding(5.dp)) { CheckCircle(i.got) }
            }
            if (!i.got) Asked(s, i, onIntent)
        }
    }
}

@Composable
private fun TripView(s: ShoppingUiState, onIntent: (ShoppingIntent) -> Unit, onBack: () -> Unit, onToast: () -> Unit) {
    val items = s.tripItems; val got = items.count { it.got }
    HomeScaffold(
        tr("بتشتري دلوقتي", "Shopping now"), onBack, s.toast, onToast, scrollKey = "trip",
        bar = { HomeBar { Cta(tr("خلصت، دفعت كام؟", "Done. What did it cost?"), { onIntent(ShoppingIntent.DoneClicked) }, Modifier.weight(1f), if (got == items.size) CtaKind.Lime else CtaKind.Strong) } },
    ) {
        Spacer(Modifier.height(14.dp)); ProgressLine(if (items.isEmpty()) 0f else got / items.size.toFloat())
        Text(tr("$got من ${items.size}", "$got of ${items.size}"), style = sub(), modifier = Modifier.padding(top = 4.dp))
        ByPlace(items) { place, rows -> Head(place.label()); HomeCard(h = 14.dp, v = 4.dp) { TripRows(s, rows, onIntent) } }
    }
}
