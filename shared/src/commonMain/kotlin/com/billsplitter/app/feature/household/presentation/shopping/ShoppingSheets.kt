/**
 * ShoppingSheets — details, write it as you say it, new item, where to, can't find, what did it cost (design boards 3, 5, 6, 8, 10, 11).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.shopping

import com.billsplitter.app.feature.household.domain.model.thingsLabel
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.toCentsOrZero
import com.billsplitter.app.feature.household.domain.model.QtyUnit
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.label
import com.billsplitter.app.feature.household.presentation.BigAmount
import com.billsplitter.app.feature.household.presentation.CheckCircle
import com.billsplitter.app.feature.household.presentation.Cta
import com.billsplitter.app.feature.household.presentation.CtaKind
import com.billsplitter.app.feature.household.presentation.FaceView
import com.billsplitter.app.feature.household.presentation.GridTile
import com.billsplitter.app.feature.household.presentation.HomeCard
import com.billsplitter.app.feature.household.presentation.HomeChip
import com.billsplitter.app.feature.household.presentation.HomeField
import com.billsplitter.app.feature.household.presentation.HomeSheet
import com.billsplitter.app.feature.household.presentation.Line
import com.billsplitter.app.feature.household.presentation.PictureTile
import com.billsplitter.app.feature.household.presentation.PictureView
import com.billsplitter.app.feature.household.presentation.QuickButton
import com.billsplitter.app.feature.household.presentation.RoundButton
import com.billsplitter.app.feature.household.presentation.SwitchRow
import com.billsplitter.app.feature.household.presentation.TileGrid
import com.billsplitter.app.feature.household.presentation.h1
import com.billsplitter.app.feature.household.presentation.homeCurrency
import com.billsplitter.app.feature.household.presentation.homeMoney
import com.billsplitter.app.feature.household.presentation.strong
import com.billsplitter.app.feature.household.presentation.sub

@Composable
internal fun ShoppingSheets(s: ShoppingUiState, onIntent: (ShoppingIntent) -> Unit) {
    if (s.sheet != null && s.list != null) HomeSheet({ onIntent(ShoppingIntent.SheetClosed) }) { ShoppingSheetContent(s, onIntent) }
}

@Composable
internal fun ColumnScope.ShoppingSheetContent(s: ShoppingUiState, onIntent: (ShoppingIntent) -> Unit) {
    when (val x = s.sheet) {
        is ShopSheet.Details -> DetailsSheet(s, x, onIntent)
        is ShopSheet.Write -> WriteSheet(s, x, onIntent)
        is ShopSheet.NewItem -> NewItemSheet(s, x, onIntent)
        is ShopSheet.Where -> WhereSheet(s, x, onIntent)
        is ShopSheet.Missing -> MissingSheet(s, x, onIntent)
        is ShopSheet.Cost -> CostSheet(s, x, onIntent)
        null -> Unit
    }
}

@Composable
private fun ColumnScope.DetailsSheet(s: ShoppingUiState, x: ShopSheet.Details, onIntent: (ShoppingIntent) -> Unit) {
    val i = s.list?.onList(x.key) ?: return; val measure = s.item(x.key)?.measure ?: com.billsplitter.app.feature.household.domain.model.Measure.Pieces; val q = i.quantity
    PictureTile(s.picture(x.key), 120.dp, Modifier.align(Alignment.CenterHorizontally))
    Text(i.name, style = h1(), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        RoundButton(AppIcon.Minus, tr("أقل", "Less"), { onIntent(ShoppingIntent.Stepped(x.key, false)) }, size = 56.dp, filled = true)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(q.label(), style = h1().copy(fontSize = androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp), lineHeight = androidx.compose.ui.unit.TextUnit(39f, androidx.compose.ui.unit.TextUnitType.Sp)), textAlign = TextAlign.Center)
            if (q.unit == QtyUnit.Kg && q.amount < 1) Text(tr("${(q.amount * 1000).toInt()} جرام", "${(q.amount * 1000).toInt()} g"), style = sub())
        }
        RoundButton(AppIcon.Plus, tr("أكتر", "More"), { onIntent(ShoppingIntent.Stepped(x.key, true)) }, size = 56.dp, filled = true)
    }
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        measure.stopsFor(q.unit).take(8).chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { v -> QuickButton(q.copy(amount = v).label(short = true), kotlin.math.abs(v - q.amount) < 1e-6, Modifier.weight(1f)) { onIntent(ShoppingIntent.AmountPicked(x.key, v)) } }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    if (measure.units.size > 1) Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        measure.units.forEach { u ->
            HomeChip(when (u) { QtyUnit.Money -> tr("بالفلوس", "By price"); QtyUnit.Kg -> tr("بالكيلو", "By weight"); QtyUnit.Piece -> if (measure.unit == QtyUnit.Kg) tr("بالواحدة", "By piece") else tr("بالعدد", "By amount"); else -> tr("بالعدد", "By amount") }, q.unit == u) { if (q.unit != u) onIntent(ShoppingIntent.UnitPicked(x.key, u)) }
        }
    }
    HomeField(i.note, { onIntent(ShoppingIntent.NoteChanged(x.key, it)) }, tr("ملاحظة: ناشفة، شرايح، ماركة…", "Note: firm, sliced, brand…"), Modifier.fillMaxWidth().padding(top = 14.dp), label = tr("ملاحظة", "Note"))
    HomeCard(Modifier.padding(top = 10.dp), v = 2.dp) {
        if (s.urgentEnabled) { SwitchRow(tr("ضروري", "Urgent"), i.urgent, tr("بيوصل لكل اللي في البيت دلوقتي", "Everyone at home hears about it now")) { onIntent(ShoppingIntent.UrgentToggled(x.key)) }; Line() }
        SwitchRow(tr("كل أسبوع", "Every week"), i.weekly) { onIntent(ShoppingIntent.WeeklyToggled(x.key)) }
    }
    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(64.dp, 56.dp).clip(RoundedCornerShape(20.dp)).background(AppColors.Soft).clickable(role = Role.Button) { onIntent(ShoppingIntent.Removed(x.key)) }, contentAlignment = Alignment.Center) { AppIconView(AppIcon.Trash, size = 20.dp, tint = AppColors.Red) }
        Cta(tr("تمام", "Done"), { onIntent(ShoppingIntent.SheetClosed) }, Modifier.weight(1f))
    }
}

@Composable
private fun WriteSheet(s: ShoppingUiState, x: ShopSheet.Write, onIntent: (ShoppingIntent) -> Unit) {
    Text(tr("اكتبها زي ما بتقولها", "Write it as you say it"), style = h1())
    HomeField(x.text, { onIntent(ShoppingIntent.WriteChanged(it)) }, tr("هات نص كيلو جبنة رومي وربع لانشون وكرتونة بيض…", "Half a kilo of Roumy cheese, a tray of eggs…"), Modifier.fillMaxWidth().padding(top = 14.dp), minLines = 3, size = 18, label = tr("الليستة", "The list"))
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("جرّب مثال", "Try an example"), style = strong(13).copy(color = AppColors.Select), modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onIntent(ShoppingIntent.ExampleClicked) }.padding(horizontal = 4.dp, vertical = 12.dp))
        Spacer(Modifier.weight(1f))
        if (s.voiceEnabled) Row(
            Modifier.height(44.dp).clip(CircleShape).background(AppColors.Action).clickable(role = Role.Button) { onIntent(ShoppingIntent.MicClicked) }.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) { AppIconView(AppIcon.Mic, size = 18.dp, tint = AppColors.OnAction); Text(tr("قولها", "Say it"), style = strong(14).copy(color = AppColors.OnAction)) }
    }
    if (x.found.isEmpty()) return
    Text(tr("فهمت ${thingsLabel(x.found.size)}", "Got ${thingsLabel(x.found.size)}"), style = sub(), modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
    HomeCard(h = 14.dp, v = 2.dp) {
        x.found.forEachIndexed { n, p ->
            if (n > 0) Line()
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PictureTile(s.picture(p.key.orEmpty()), 46.dp)
                Column(Modifier.weight(1f)) {
                    Text(p.key?.let { s.item(it)?.name } ?: p.text, style = strong())
                    Text(listOfNotNull(p.quantity.label(), p.note.ifBlank { null }, tr("صنف جديد", "new item").takeIf { p.key == null }).joinToString(tr("، ", ", ")), style = sub())
                }
                if (p.urgent && s.urgentEnabled) Text(tr("ضروري", "Urgent"), style = sub(12).copy(color = AppColors.Red, fontWeight = FontWeight.SemiBold))
            }
        }
    }
    if (s.aiEnabled && x.unknown > 0) Cta(
        if (x.asking) tr("بيفهمها...", "Working it out...") else if (x.unknown == 1) tr("خلّي الـ AI يفهم الصنف الجديد", "Let AI work out the new item") else tr("خلّي الـ AI يفهم ${thingsLabel(x.unknown)} جديدة", "Let AI work out ${x.unknown} new items"),
        { onIntent(ShoppingIntent.UnderstandClicked) }, Modifier.fillMaxWidth().padding(top = 14.dp), CtaKind.Soft, AppIcon.Sparkle, enabled = !x.asking,
    )
    if (x.consent) ConfirmDialog(
        tr("نسأل الـ AI عن الكلمات دي؟", "Ask AI about these words?"),
        tr("الكلمات اللي مفهمناهاش بس بتتبعت لسيرفرنا ومنه لـ Gemini من Google علشان نعرف هي إيه. سيرفرنا مش بيحتفظ بالطلب ده، وتقدر تسحب موافقتك من الإعدادات.", "Only the words we didn't understand go to our server and from there to Google's Gemini, to find out what they are. Our server doesn't keep this request, and you can withdraw consent in Settings."),
        tr("موافق", "Agree"), { onIntent(ShoppingIntent.AiConsentAccepted) }, { onIntent(ShoppingIntent.AiConsentDismissed) },
    )
    Cta(tr("ضيف ${thingsLabel(x.found.size)}", "Add ${thingsLabel(x.found.size)}"), { onIntent(ShoppingIntent.WriteAdded) }, Modifier.fillMaxWidth().padding(top = 14.dp), CtaKind.Lime, enabled = !s.isBusy && !x.asking)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.NewItemSheet(s: ShoppingUiState, x: ShopSheet.NewItem, onIntent: (ShoppingIntent) -> Unit) {
    Text(tr("صنف جديد", "New item"), style = h1())
    Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp).clickable(role = Role.Button) { onIntent(ShoppingIntent.CameraClicked) }) {
        PictureTile(s.picture("").copy(photo = x.photo), 136.dp)
        Box(Modifier.align(Alignment.BottomEnd).size(48.dp).clip(CircleShape).background(AppColors.Action).border(3.dp, AppColors.Bg, CircleShape), contentAlignment = Alignment.Center) { AppIconView(AppIcon.Camera, size = 22.dp, tint = AppColors.OnAction) }
    }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        HomeChip(if (x.photo == null) tr("صوّره", "Take a photo") else tr("صوّره تاني", "Retake")) { onIntent(ShoppingIntent.CameraClicked) }
        HomeChip(tr("من الصور", "From photos")) { onIntent(ShoppingIntent.GalleryClicked) }
    }
    HomeField(x.name, { onIntent(ShoppingIntent.NewItemNamed(it)) }, tr("الاسم", "Name"), Modifier.fillMaxWidth())
    Text(tr("بنجيبه منين؟", "Where do you buy it?"), style = sub(), modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { ShopPlace.entries.forEach { p -> HomeChip(p.label(), x.place == p) { onIntent(ShoppingIntent.NewItemPlaced(p)) } } }
    Cta(tr("ضيفه لليستة", "Add to the list"), { onIntent(ShoppingIntent.NewItemSaved) }, Modifier.fillMaxWidth().padding(top = 18.dp), CtaKind.Lime, enabled = x.name.isNotBlank() && !s.isBusy)
}

@Composable
private fun WhereSheet(s: ShoppingUiState, x: ShopSheet.Where, onIntent: (ShoppingIntent) -> Unit) {
    val by = s.open.groupBy { it.place }; val n = x.places.sumOf { by[it]?.size ?: 0 }
    Text(tr("رايح فين؟", "Where are you going?"), style = h1())
    Text(tr("الباقي يفضل في الليستة", "The rest stays on the list"), style = sub(14), modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
    ShopPlace.entries.forEach { p ->
        val items = by[p] ?: return@forEach; val on = p in x.places
        HomeCard(Modifier.padding(top = 9.dp), selected = on, onClick = { onIntent(ShoppingIntent.PlaceToggled(p)) }, h = 14.dp, v = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) { Text(p.label(), style = strong()); Text(thingsLabel(items.size), style = sub()) }
                items.take(3).forEach { PictureView(s.picture(it.key), 32.dp) }
                CheckCircle(on)
            }
        }
    }
    Cta(tr("هجيب ${thingsLabel(n)}، بلّغهم", "Get ${thingsLabel(n)}, tell them"), { onIntent(ShoppingIntent.TripStarted) }, Modifier.fillMaxWidth().padding(top = 18.dp), CtaKind.Lime, enabled = n > 0 && !s.isBusy)
}

@Composable
private fun MissingSheet(s: ShoppingUiState, x: ShopSheet.Missing, onIntent: (ShoppingIntent) -> Unit) {
    val i = s.list?.items?.firstOrNull { it.id == x.itemId } ?: return; val by = s.list.person(i.addedBy)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PictureTile(s.picture(i.key), 60.dp); Text(tr("مش لاقي ${i.name}؟", "Can't find ${i.name}?"), style = h1(), modifier = Modifier.weight(1f))
    }
    if (x.swaps.isNotEmpty()) {
        Text(tr("هات بداله", "Get this instead"), style = sub(), modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 10.dp))
        TileGrid(x.swaps) { o, m -> GridTile(o.name, s.picture(o.key), m, badge = if (x.picked == o.key) "✓" else null) { onIntent(ShoppingIntent.SwapPicked(o.key)) } }
        val picked = x.swaps.firstOrNull { it.key == x.picked }
        if (by != null && !by.isMe) Cta(tr("اسأل ${by.name}", "Ask ${by.name}"), { onIntent(ShoppingIntent.SwapAsked) }, Modifier.fillMaxWidth().padding(top = 18.dp), enabled = picked != null && !s.isBusy)
        Cta(if (picked != null) tr("هاخد ${picked.name} على طول", "Just take ${picked.name}") else tr("اختار بديل", "Pick one"), { onIntent(ShoppingIntent.SwapTaken) }, Modifier.fillMaxWidth().padding(top = 10.dp), if (by == null || by.isMe) CtaKind.Strong else CtaKind.Soft, enabled = picked != null && !s.isBusy)
    }
    Cta(tr("سيبها للمرة الجاية", "Leave it for next time"), { onIntent(ShoppingIntent.SheetClosed) }, Modifier.fillMaxWidth().padding(top = 10.dp), CtaKind.Soft)
}

@Composable
private fun CostSheet(s: ShoppingUiState, x: ShopSheet.Cost, onIntent: (ShoppingIntent) -> Unit) {
    val people = s.list?.people.orEmpty(); val cents = x.amount.toCentsOrZero(); val code = s.list?.currency.orEmpty(); val n = s.list?.memberCount ?: 0
    Text(tr("دفعت كام؟", "How much did you pay?"), style = h1(), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(20.dp)); BigAmount(x.amount, homeCurrency(code)) { onIntent(ShoppingIntent.CostChanged(it)) }
    Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) { people.take(6).forEach { FaceView(it.face(), 38.dp) } }
    Text(if (cents > 0 && n > 0) tr("كل واحد عليه ${homeMoney(cents / n, code)}", "Each owes ${homeMoney(cents / n, code)}") else tr("هتتقسم على كل اللي في الجروب", "Split between everyone in the group"), style = sub(15), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 20.dp))
    Cta(tr("سجّل وقسّم على البيت", "Save and split"), { onIntent(ShoppingIntent.TripEnded(true)) }, kind = CtaKind.Lime, enabled = cents > 0 && !s.isBusy)
    Cta(tr("من غير تقسيم", "Don't split"), { onIntent(ShoppingIntent.TripEnded(false)) }, Modifier.fillMaxWidth().padding(top = 10.dp), CtaKind.Soft, enabled = !s.isBusy)
}
