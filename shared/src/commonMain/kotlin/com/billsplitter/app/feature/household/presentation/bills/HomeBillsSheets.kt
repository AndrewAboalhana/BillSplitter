/**
 * HomeBillsSheets — what needs paying, the bill itself, its details, remind, paid (design boards 3, 4, 5, 7, 8, 9).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.bills

import com.billsplitter.app.feature.household.domain.model.whenLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.shortDay
import com.billsplitter.app.core.ui.toCentsOrZero
import com.billsplitter.app.feature.household.domain.model.HomeBill
import com.billsplitter.app.feature.household.domain.model.HomeMember
import com.billsplitter.app.feature.household.domain.model.NudgeTime
import com.billsplitter.app.feature.household.domain.model.daysBetween
import com.billsplitter.app.feature.household.presentation.BigAmount
import com.billsplitter.app.feature.household.presentation.CheckCircle
import com.billsplitter.app.feature.household.presentation.Cta
import com.billsplitter.app.feature.household.presentation.CtaKind
import com.billsplitter.app.feature.household.presentation.FaceStack
import com.billsplitter.app.feature.household.presentation.FaceView
import com.billsplitter.app.feature.household.presentation.GridTile
import com.billsplitter.app.feature.household.presentation.HomeCard
import com.billsplitter.app.feature.household.presentation.HomeChip
import com.billsplitter.app.feature.household.presentation.HomeField
import com.billsplitter.app.feature.household.presentation.HomeSheet
import com.billsplitter.app.feature.household.presentation.Line
import com.billsplitter.app.feature.household.presentation.PictureTile
import com.billsplitter.app.feature.household.presentation.RoundButton
import com.billsplitter.app.feature.household.presentation.SwitchRow
import com.billsplitter.app.feature.household.presentation.TileGrid
import com.billsplitter.app.feature.household.presentation.h1
import com.billsplitter.app.feature.household.presentation.homeCurrency
import com.billsplitter.app.feature.household.presentation.homeMoney
import com.billsplitter.app.feature.household.domain.model.joinNames
import com.billsplitter.app.feature.household.presentation.strong
import com.billsplitter.app.feature.household.presentation.sub

@Composable
internal fun HomeBillsSheets(s: HomeBillsUiState, onIntent: (HomeBillsIntent) -> Unit) {
    if (s.sheet != null && s.bills != null) HomeSheet({ onIntent(HomeBillsIntent.SheetClosed) }) { HomeBillsSheetContent(s, onIntent) }
}

@Composable
internal fun ColumnScope.HomeBillsSheetContent(s: HomeBillsUiState, onIntent: (HomeBillsIntent) -> Unit) {
    when (val x = s.sheet) {
        BillSheet.Kinds -> KindsSheet(s, onIntent)
        is BillSheet.Edit -> EditSheet(s, x, onIntent)
        is BillSheet.Info -> s.bill(x.billId)?.let { InfoSheet(s, it, onIntent) }
        is BillSheet.Remind -> s.bill(x.billId)?.let { RemindSheet(s, x, it, onIntent) }
        is BillSheet.Pay -> s.bill(x.billId)?.let { PaySheet(s, x, it, onIntent) }
        null -> Unit
    }
}

private fun HomeMember.shown() = if (isMe) tr("إنت", "You") else name

@Composable
private fun KindsSheet(s: HomeBillsUiState, onIntent: (HomeBillsIntent) -> Unit) {
    Text(tr("إيه اللي بيتدفع؟", "What needs paying?"), style = h1())
    TileGrid(s.catalog?.billKinds.orEmpty(), Modifier.padding(top = 18.dp)) { k, m -> GridTile(k.name, s.picture(k.key), m) { onIntent(HomeBillsIntent.KindPicked(k.key)) } }
}

@Composable
private fun ColumnScope.EditSheet(s: HomeBillsUiState, x: BillSheet.Edit, onIntent: (HomeBillsIntent) -> Unit) {
    val b = s.bills ?: return; val d = x.draft; val cents = x.amount.toCentsOrZero(); val shape = RoundedCornerShape(20.dp)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PictureTile(s.picture(d.kind), 64.dp)
        HomeField(d.name, { t -> onIntent(HomeBillsIntent.DraftChanged { copy(name = t.take(40)) }) }, tr("الاسم", "Name"), Modifier.weight(1f), size = 18, bold = true)
    }
    Row(Modifier.padding(top = 12.dp).fillMaxWidth().clip(shape).background(AppColors.Card).border(1.dp, AppColors.Hair, shape).padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr("المبلغ", "Amount"), style = strong().copy(fontWeight = FontWeight.Normal), modifier = Modifier.weight(1f))
        val style = strong(18).copy(textAlign = TextAlign.End)
        BasicTextField(
            x.amount, { v -> onIntent(HomeBillsIntent.AmountChanged(v.filter { it.isDigit() || it == '.' || it == ',' || it == '٫' }.take(9))) }, Modifier.width(120.dp).semantics { contentDescription = tr("المبلغ", "Amount") }, singleLine = true, textStyle = style,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), cursorBrush = SolidColor(AppColors.Select),
            decorationBox = { inner -> Box(contentAlignment = Alignment.CenterEnd) { if (x.amount.isEmpty()) Text(tr("لسه", "Not yet"), style = sub(16), textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()); inner() } },
        )
        Text(homeCurrency(b.currency), style = sub())
    }
    Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("على مين؟", "Who's it for?"), style = strong(), modifier = Modifier.weight(1f)); Text(tr("اختار واحد أو أكتر", "Pick one or more"), style = sub())
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = if (b.members.size <= 4) Arrangement.SpaceAround else Arrangement.spacedBy(8.dp)) {
        b.members.forEach { m ->
            val on = m.id in d.people
            Column(Modifier.width(76.dp).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Checkbox) { onIntent(HomeBillsIntent.PersonToggled(m.id)) }.semantics { selected = on }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Box(Modifier.size(64.dp).then(if (on) Modifier.border(3.dp, AppColors.Select, CircleShape) else Modifier), contentAlignment = Alignment.Center) { FaceView(m.face(), 50.dp) }
                    if (on) CheckCircle(true, 22.dp, Modifier.align(Alignment.TopEnd))
                }
                Text(m.shown(), style = sub().copy(color = AppColors.Text, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
            }
        }
    }
    if (d.people.size > 1) Row(Modifier.padding(top = 14.dp).fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Choice(tr("أي حد يدفع", "Anyone pays"), tr("أول واحد يدفعها تتقفل عند الكل", "The first to pay closes it for all"), !d.shared, Modifier.weight(1f)) { onIntent(HomeBillsIntent.DraftChanged { copy(shared = false) }) }
        Choice(tr("كل واحد نصيبه", "A share each"), if (cents > 0) tr("${homeMoney(cents / d.people.size, b.currency)} على كل واحد", "${homeMoney(cents / d.people.size, b.currency)} each") else tr("المبلغ بيتقسم عليهم", "The amount is split"), d.shared, Modifier.weight(1f)) { onIntent(HomeBillsIntent.DraftChanged { copy(shared = true) }) }
    }
    HomeCard(Modifier.padding(top = 18.dp), h = 14.dp, v = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tr("ميعادها", "Due"), style = strong().copy(fontWeight = FontWeight.Normal))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Text(shortDay(d.due), style = strong()); Text(whenLabel(daysBetween(b.today, d.due)), style = sub()) }
            }
            RoundButton(AppIcon.Minus, tr("يوم أقل", "Day earlier"), { onIntent(HomeBillsIntent.DayMoved(-1)) })
            RoundButton(AppIcon.Plus, tr("يوم أكتر", "Day later"), { onIntent(HomeBillsIntent.DayMoved(1)) })
        }
    }
    HomeCard(Modifier.padding(top = 10.dp), v = 2.dp) {
        SwitchRow(tr("كل شهر", "Every month"), d.monthly) { onIntent(HomeBillsIntent.DraftChanged { copy(monthly = !monthly) }) }
        Line(); SwitchRow(tr("التطبيق يفكّر لوحده", "Remind automatically"), d.autoRemind, tr("قبلها بـ 3 أيام، ويومها الصبح", "3 days before, and that morning")) { onIntent(HomeBillsIntent.DraftChanged { copy(autoRemind = !autoRemind) }) }
        Line(); SwitchRow(tr("البيت كله يشوفها", "Everyone at home sees it"), !d.onlyUs, if (d.onlyUs) tr("إنت واللي عليهم بس", "Only you and who it's for") else joinNames(b.members.take(4).map { it.shown() })) { onIntent(HomeBillsIntent.DraftChanged { copy(onlyUs = !onlyUs) }) }
    }
    Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (d.id != null) Box(Modifier.size(64.dp, 56.dp).clip(shape).background(AppColors.Soft).clickable(role = Role.Button) { onIntent(HomeBillsIntent.RemoveClicked) }.semantics { contentDescription = tr("شيلها", "Remove") }, contentAlignment = Alignment.Center) { AppIconView(AppIcon.Trash, size = 20.dp, tint = AppColors.Red) }
        Cta(if (d.id == null) tr("ضيفها", "Add it") else tr("حفظ", "Save"), { onIntent(HomeBillsIntent.SaveClicked) }, Modifier.weight(1f), CtaKind.Lime, enabled = d.people.isNotEmpty() && d.name.isNotBlank() && !s.isBusy)
    }
}

@Composable
private fun Choice(title: String, caption: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(modifier.fillMaxHeight().clip(shape).background(AppColors.Card).border(if (on) 2.dp else 1.dp, if (on) AppColors.Select else AppColors.Hair, shape).clickable(role = Role.RadioButton, onClick = onClick).semantics { selected = on }.padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(title, style = strong(15)); Text(caption, style = sub().copy(lineHeight = sub().fontSize * 1.4f), modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun InfoSheet(s: HomeBillsUiState, x: HomeBill, onIntent: (HomeBillsIntent) -> Unit) {
    val b = s.bills ?: return; val me = s.me; val mine = x.isMine(me); val many = x.people.size > 1; val by = b.members.firstOrNull { it.userId != null && it.userId == x.createdBy }
    val others = x.waiting.filter { it != me }.mapNotNull(b::member)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PictureTile(s.picture(x.kind), 64.dp)
        Column(Modifier.weight(1f)) {
            Text(s.title(x.kind, x.name), style = h1())
            Text(listOfNotNull(by?.let { if (it.isMe) tr("إنت ضفتها", "Added by you") else tr("من ${it.name}", "From ${it.name}") }, tr("كل شهر", "monthly").takeIf { x.monthly }, tr("خاصة", "private").takeIf { x.onlyUs }).joinToString(tr("، ", ", ")), style = sub())
        }
        if (b.writable) RoundButton(AppIcon.Pencil, tr("تعديل", "Edit"), { onIntent(HomeBillsIntent.EditClicked(x.id)) })
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(x.cents?.let { homeMoney(it, b.currency) } ?: tr("المبلغ لسه", "No amount yet"), style = strong(if (x.cents != null) 38 else 28).copy(lineHeight = strong(38).fontSize * 1.5f), textAlign = TextAlign.Center)
        Text(whenLabel(x.daysLeft), style = strong(15).copy(color = if (x.daysLeft < 0) AppColors.Red else AppColors.Select), modifier = Modifier.padding(vertical = 4.dp))
        if (x.prevCents != null) Text(tr("الشهر اللي فات ${homeMoney(x.prevCents, b.currency)}", "Last month ${homeMoney(x.prevCents, b.currency)}"), style = sub())
    }
    if (many) Row(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        val share = x.people.firstOrNull()?.let(x::owedBy)
        Text(
            if (x.shared) (if (share != null) tr("كل واحد نصيبه ${homeMoney(share, b.currency)}", "Each pays ${homeMoney(share, b.currency)}") else tr("كل واحد يدفع نصيبه", "Each pays a share")) else if (me in x.people) tr("أي حد فيكم يدفع", "Any of you can pay") else tr("أي حد فيهم يدفع", "Any of them can pay"),
            style = strong(), modifier = Modifier.weight(1f),
        )
        if (x.shared) Text(tr("${x.paid.size} من ${x.people.size}", "${x.paid.size} of ${x.people.size}"), style = sub())
    }
    HomeCard(v = 2.dp) {
        x.people.mapNotNull(b::member).forEachIndexed { i, m ->
            if (i > 0) Line()
            val paid = x.hasPaid(m.id); val claims = x.claimedBy == m.id
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FaceView(m.face(), 38.dp); Text(m.shown(), style = strong().copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(
                    when {
                        paid -> tr("اتدفع", "Paid"); claims -> if (m.isMe) tr("هتدفعها", "Paying it") else tr("هيدفعها", "Paying it")
                        x.claimedBy != null -> tr("مش مطلوب", "Nothing to do"); x.shared || !many -> tr("لسه", "Not yet"); m.isMe -> tr("تقدر تدفعها", "Can pay it"); else -> tr("يقدر يدفعها", "Can pay it")
                    },
                    style = sub().copy(color = if (paid || claims) AppColors.Select else AppColors.Text2, fontWeight = if (paid || claims) FontWeight.SemiBold else FontWeight.Normal),
                )
                if (paid) CheckCircle(true, 26.dp)
            }
        }
    }
    if (!b.writable) return
    if (mine) {
        Cta(if (x.shared) tr("دفعت نصيبي", "I paid my share") else tr("دفعتها", "I paid it"), { onIntent(HomeBillsIntent.PayClicked(x.id)) }, Modifier.fillMaxWidth().padding(top = 18.dp), CtaKind.Lime)
        if (!x.shared && many) Cta(if (x.claimedBy == me) tr("مش هقدر أدفعها", "I can't pay it after all") else tr("أنا هدفعها", "I'll pay it"), { onIntent(HomeBillsIntent.ClaimClicked(x.id)) }, Modifier.fillMaxWidth().padding(top = 10.dp), CtaKind.Soft, enabled = !s.isBusy)
    }
    if (others.isNotEmpty() && x.claimedBy != me) Cta(tr("فكّر ${joinNames(others.map { it.name })}", "Remind ${joinNames(others.map { it.name })}"), { onIntent(HomeBillsIntent.RemindClicked(x.id)) }, Modifier.fillMaxWidth().padding(top = if (mine) 10.dp else 18.dp), if (mine) CtaKind.Soft else CtaKind.Strong)
}

@Composable
private fun RemindSheet(s: HomeBillsUiState, x: BillSheet.Remind, bill: HomeBill, onIntent: (HomeBillsIntent) -> Unit) {
    val b = s.bills ?: return; val to = (bill.claimedBy?.let { listOf(it) } ?: bill.waiting).filter { it != s.me }.mapNotNull(b::member); val many = to.size > 1; val name = s.title(bill.kind, bill.name); val w = whenLabel(bill.daysLeft)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr("فكّر ${joinNames(to.map { it.name })}", "Remind ${joinNames(to.map { it.name })}"), style = h1(), modifier = Modifier.weight(1f)); FaceStack(to.map { it.face() }, 34.dp)
    }
    Text(if (many) tr("هتوصلهم كده", "This is what arrives") else tr("هتوصل كده", "This is what arrives"), style = sub(), modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp))
    // the same words bill_send() puts in the notification
    val from = tr("تذكير من ${b.me?.name.orEmpty()}", "Reminder from ${b.me?.name.orEmpty()}") + if (bill.cents != null && !bill.onlyUs) " · ${homeMoney(bill.cents, b.currency)}" else ""
    listOf(
        from + if (bill.people.size > 1 && !bill.shared && bill.claimedBy == null) tr(" · أي حد فيكم يدفعها", " · either of you can pay") else "",
        from + tr(" · شكراً مقدماً", " · thank you"),
    ).forEachIndexed { i, text ->
        HomeCard(Modifier.padding(top = 8.dp), selected = x.polite == (i == 1), onClick = { onIntent(HomeBillsIntent.RemindTextPicked(i == 1)) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PictureTile(s.picture(bill.kind), 44.dp)
                Column(Modifier.weight(1f)) { Text("$name: ${w.lowercase()}", style = strong(15), maxLines = 1, overflow = TextOverflow.Ellipsis); Text(text, style = sub()) }
            }
        }
    }
    Row(Modifier.padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOfNotNull(NudgeTime.Now to tr("دلوقتي", "Now"), NudgeTime.Evening to tr("بالليل", "Tonight"), (NudgeTime.DueDay to tr("يوم ميعادها", "On the day")).takeIf { bill.daysLeft > 0 }).forEach { (t, l) -> HomeChip(l, x.time == t) { onIntent(HomeBillsIntent.RemindTimePicked(t)) } }
    }
    Cta(tr("ابعت", "Send"), { onIntent(HomeBillsIntent.RemindSent) }, kind = CtaKind.Lime, enabled = to.isNotEmpty() && !s.isBusy)
    Text(tr("مرة واحدة في اليوم لكل فاتورة", "Once a day for each bill"), style = sub(), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
}

@Composable
private fun ColumnScope.PaySheet(s: HomeBillsUiState, x: BillSheet.Pay, bill: HomeBill, onIntent: (HomeBillsIntent) -> Unit) {
    val b = s.bills ?: return; val ok = x.amount.toCentsOrZero() > 0 && !s.isBusy
    val split = if (bill.people.size > 1) bill.people.mapNotNull(b::member) else b.members
    PictureTile(s.picture(bill.kind), 64.dp, Modifier.align(Alignment.CenterHorizontally))
    Text(s.title(bill.kind, bill.name) + if (bill.shared) tr("، نصيبك", ", your share") else "", style = h1(), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp))
    BigAmount(x.amount, homeCurrency(b.currency)) { onIntent(HomeBillsIntent.PayAmountChanged(it)) }
    Spacer(Modifier.height(24.dp))
    Cta(tr("اتدفعت", "It's paid"), { onIntent(HomeBillsIntent.Paid(false)) }, kind = CtaKind.Lime, enabled = ok)
    if (!bill.shared && !bill.onlyUs && split.size > 1) Cta(
        if (bill.people.size > 1 && split.size <= 3) tr("اتدفعت، وقسّمها على ${joinNames(split.map { it.shown() })}", "Paid, split with ${joinNames(split.filter { !it.isMe }.map { it.name })}") else tr("اتدفعت، وقسّمها على البيت", "Paid, split with home"),
        { onIntent(HomeBillsIntent.Paid(true)) }, Modifier.fillMaxWidth().padding(top = 10.dp), CtaKind.Soft, enabled = ok, leading = { FaceStack(split.map { it.face() }, 26.dp, 3) },
    )
    Text(tr("الدفع نفسه بره التطبيق، هنا بنسجّل بس", "You pay outside the app. This only records it"), style = sub(), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
}
