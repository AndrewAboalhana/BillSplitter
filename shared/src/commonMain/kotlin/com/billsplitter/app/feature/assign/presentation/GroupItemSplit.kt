/**
 * GroupItemSplit — "وزّع الأصناف" for a group expense (canvas › Groups › SplitPick / SplitPickBig / SplitPickUnits).
 *
 * - One card with every item always open: name, pencil (fix what the AI misread), price, and who is on it.
 * - Up to 5 people: photo + name chips (lime + check when on). More: a 5-column grid of faces with the name under each.
 * - "الكل" puts everyone on the item in one tap.
 * - Lines with several units ("2× بيتزا") split together by default and expand to give each unit its own people.
 * - "كل واحد عليه" totals with names. The bottom button says how many items still have nobody.
 *
 * Created by Andrew Abo Alhana — AA
 */
@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.billsplitter.app.feature.assign.presentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.currencyLabel
import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.profile.presentation.AvatarImage

/** From this many people on, chips would take several lines per item, so faces go into a grid. */
private const val GRID_FROM = 6
private const val GRID_COLUMNS = 5

@Composable
internal fun GroupItemSplitContent(uiState: AssignUiState, snackbar: SnackbarHostState, onIntent: (AssignIntent) -> Unit) {
    val bill = uiState.bill
    val left = bill.items.size - bill.assignedCount
    uiState.editor?.let { ItemEditorSheet(it, currencyLabel(bill.currency), onIntent) }
    StepScaffold(
        snackbar = snackbar,
        title = tr("وزّع الأصناف", "Split the items"),
        topBack = { onIntent(AssignIntent.BackClicked) },
        bottomLabel = when {
            left == 0 -> tr("تمام", "Done")
            left == 1 -> tr("فاضل صنف واحد", "1 item left")
            left == 2 -> tr("فاضل صنفين", "2 items left")
            else -> tr("فاضل $left ${if (left <= 10) "أصناف" else "صنف"}", "$left items left")
        },
        bottomEnabled = bill.items.isNotEmpty() && left == 0,
        onBottomClick = { onIntent(AssignIntent.NextClicked) },
    ) {
        Text(
            tr("دوس على اللي شارك في كل صنف", "Tap everyone who shared each item"),
            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 14.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        val names = personLabels(bill.people)
        SplitCard(gap = 14.dp) {
            bill.items.forEachIndexed { i, item ->
                if (i > 0) RowDivider()
                ItemBlock(item, uiState, names, onIntent)
            }
            if (bill.items.isNotEmpty()) RowDivider()
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onIntent(AssignIntent.EditorOpened(null)) }.heightIn(min = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIconView(AppIcon.Plus, size = 18.dp, tint = AppColors.Gold)
                Text(tr("ضيف صنف ناقص", "Add a missing item"), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold, fontSize = 15.sp))
            }
        }
        OwesCard(uiState, names)
    }
}

@Composable
private fun ItemBlock(item: BillItem, uiState: AssignUiState, names: Map<String, String>, onIntent: (AssignIntent) -> Unit) {
    val bill = uiState.bill
    val perUnit = bill.isPerUnit(item)
    val open = item.qty > 1 && item.id in uiState.expanded
    val whole = bill.assignments[item.id].orEmpty()
    Column(Modifier.fillMaxWidth().animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (item.qty > 1) Text(
                "${item.qty}×", modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(AppColors.Action).padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelMedium.copy(color = AppColors.OnAction, fontWeight = FontWeight.Bold, fontSize = 14.sp),
            )
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(item.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                EditButton(item.name) { onIntent(AssignIntent.EditorOpened(item.id)) }
            }
            Text(
                "${item.price.formatShort()} ${currencyLabel(bill.currency)}",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), maxLines = 1,
            )
        }
        if (!perUnit) {
            if (whole.isEmpty()) Nobody()
            People(bill.people, whole, names, showAll = true, onAll = { onIntent(AssignIntent.EveryoneToggled(item.id)) }) { onIntent(AssignIntent.ItemPersonToggled(item.id, it)) }
        }
        if (item.qty > 1) {
            val done = bill.assignedUnits(item)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AppColors.Bg3.copy(alpha = 0.7f)).clickable(role = Role.Button) { onIntent(AssignIntent.ItemExpandToggled(item.id)) }
                    .heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (perUnit) tr("اتوزّع $done من ${item.qty}", "$done of ${item.qty} assigned") else tr("وزّع كل واحدة لوحدها", "Split each one separately"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (perUnit && done < item.qty) AppColors.OnPeach else AppColors.Text),
                    modifier = Modifier.weight(1f),
                )
                // Points down when closed, up when open; the glyph mirrors itself in LTR, so the turn flips too.
                val down = if (com.billsplitter.app.core.i18n.I18n.isRtl) -90f else 90f
                AppIconView(AppIcon.ChevronLeft, Modifier.rotate(if (open) -down else down), size = 18.dp, tint = AppColors.Text2)
            }
        }
        if (open) {
            for (k in 0 until item.qty) {
                val on = if (perUnit) bill.unitPeople(item, k) else whole
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(AppColors.Bg).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${item.name} ${k + 1}", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("${item.unitPrice.formatShort()} ${currencyLabel(bill.currency)}", style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
                    }
                    if (on.isEmpty()) Nobody()
                    People(bill.people, on, names, showAll = false, onAll = {}) { onIntent(AssignIntent.UnitPersonToggled(item.id, k, it)) }
                }
            }
            if (perUnit) com.billsplitter.app.core.ui.TextLink(tr("رجّعها قسمة واحدة", "Back to one split"), { onIntent(AssignIntent.UnitsMerged(item.id)) })
        }
    }
}

@Composable
private fun Nobody() = Text(tr("لسه محدش", "Nobody yet"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnPeach, fontWeight = FontWeight.SemiBold, fontSize = 12.sp))

@Composable
private fun EditButton(itemName: String, onClick: () -> Unit) {
    val label = tr("عدّل $itemName", "Edit $itemName")
    // 30dp circle on the canvas inside a 44dp touch target.
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(AppColors.Bg3), contentAlignment = Alignment.Center) { AppIconView(AppIcon.Pencil, size = 14.dp, tint = AppColors.Text) }
    }
}

@Composable
private fun People(people: List<Person>, on: Set<String>, names: Map<String, String>, showAll: Boolean, onAll: () -> Unit, onToggle: (String) -> Unit) {
    val everyone = people.isNotEmpty() && people.all { it.id in on }
    if (people.size < GRID_FROM) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            people.forEachIndexed { i, p -> PersonChoice(p, i, names[p.id] ?: p.name, p.id in on) { onToggle(p.id) } }
            if (showAll && people.size > 1) EveryoneChip(everyone, onAll)
        }
        return
    }
    val cells: List<Person?> = if (showAll) listOf<Person?>(null) + people else people
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cells.chunked(GRID_COLUMNS).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { p ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        if (p == null) EveryoneFace(people.size, everyone, onAll) else FaceChoice(p, people.indexOf(p), shortLabel(p, names), p.id in on) { onToggle(p.id) }
                    }
                }
                repeat(GRID_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** 44dp chip: photo or initial, name; lime with a check when the person is on the item. */
@Composable
private fun PersonChoice(p: Person, index: Int, label: String, on: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) AppColors.Action else Color.Transparent, label = "chip")
    Row(
        Modifier.clip(CircleShape).background(bg).border(1.5.dp, if (on) AppColors.Action else AppColors.Text2.copy(alpha = 0.45f), CircleShape)
            .clickable(role = Role.Checkbox, onClick = onClick).semantics { selected = on }.heightIn(min = 44.dp).padding(start = 8.dp, end = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Face(p, index, 28.dp)
            if (on) CheckDot(16.dp, AppColors.OnAction, AppColors.Action, AppColors.Action, Modifier.align(Alignment.BottomEnd).offset(x = 8.dp, y = 4.dp))
        }
        Text(
            label, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = if (on) AppColors.OnAction else AppColors.Text, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium),
        )
    }
}

@Composable
private fun EveryoneChip(on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(CircleShape).background(if (on) AppColors.Action else Color.Transparent).border(1.5.dp, if (on) AppColors.Action else AppColors.Text2.copy(alpha = 0.45f), CircleShape)
            .clickable(role = Role.Checkbox, onClick = onClick).semantics { selected = on }.heightIn(min = 44.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(tr("الكل", "Everyone"), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = if (on) AppColors.OnAction else AppColors.Text2, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium))
    }
}

/** Grid cell for big groups: 42dp face with a lime ring + check when on, faded when off, name underneath. */
@Composable
private fun FaceChoice(p: Person, index: Int, label: String, on: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Checkbox, onClick = onClick).semantics { selected = on }.padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box {
            Box(Modifier.border(2.5.dp, if (on) AppColors.OnActionRing() else Color.Transparent, CircleShape).padding(5.dp).alpha(if (on) 1f else 0.6f)) { Face(p, index, 42.dp) }
            if (on) CheckDot(20.dp, AppColors.Action, AppColors.OnAction, AppColors.Card, Modifier.align(Alignment.BottomEnd))
        }
        Text(
            label, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, color = if (on) AppColors.Text else AppColors.Text2, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal),
        )
    }
}

@Composable
private fun EveryoneFace(count: Int, on: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Checkbox, onClick = onClick).semantics { selected = on }.padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.padding(5.dp).size(42.dp).clip(CircleShape).background(if (on) AppColors.Action else Color.Transparent).border(1.5.dp, if (on) AppColors.Action else AppColors.Text2.copy(alpha = 0.45f), CircleShape), contentAlignment = Alignment.Center) {
            if (on) AppIconView(AppIcon.Check, size = 18.dp, tint = AppColors.OnAction)
            else Text("$count", style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontWeight = FontWeight.SemiBold))
        }
        Text(tr("الكل", "Everyone"), maxLines = 1, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, color = AppColors.Text2, fontWeight = FontWeight.Normal))
    }
}

/** Under a face there is no room for "Andrew (you)". */
private fun shortLabel(p: Person, names: Map<String, String>): String = if (p.isMe) tr("انت", "You") else names[p.id] ?: p.name

/** Lime ring is invisible on the white card, so light mode uses the forest ink. */
private fun AppColors.OnActionRing(): Color = if (isDark) Action else Hero

@Composable
private fun CheckDot(size: Dp, bg: Color, ink: Color, ring: Color, modifier: Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(ring).padding(1.5.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        AppIconView(AppIcon.Check, size = size * 0.62f, tint = ink, strokeWidth = 3.4f)
    }
}

/** Photo, or the initial on a tint (never lime: it would vanish on a selected chip). */
@Composable
private fun Face(p: Person, index: Int, size: Dp) = AvatarImage(p.avatarUrl, p.name, size, AppColors.Avatar[1 + index % 3], AppColors.OnAction)

@Composable
private fun OwesCard(uiState: AssignUiState, names: Map<String, String>) {
    val bill = uiState.bill
    SplitCard(gap = 12.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("كل واحد عليه", "Each owes"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
            val rates = buildList {
                if (bill.effectiveServiceRate > 0) add(tr("خدمة ${bill.effectiveServiceRate.formatShort()}٪", "service ${bill.effectiveServiceRate.formatShort()}%"))
                if (bill.effectiveVatRate > 0) add(tr("ضريبة ${bill.effectiveVatRate.formatShort()}٪", "VAT ${bill.effectiveVatRate.formatShort()}%"))
            }
            if (rates.isNotEmpty()) Text(tr("شامل ", "Incl. ") + rates.joinToString(tr(" و", " & ")), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
        }
        val columns = if (bill.people.size < GRID_FROM) bill.people.size.coerceIn(1, 4) else 4
        bill.people.withIndex().chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (i, p) ->
                    Column(Modifier.weight(1f).padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Face(p, i, 38.dp)
                        Text(shortLabel(p, names), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text((uiState.shares[p.id] ?: 0.0).formatShort(), style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * What to call each person on screen: "(انت)" on me, and a number when two others share a name and neither has a photo
 * to tell them apart ("أندرو 1", "أندرو 2").
 */
internal fun personLabels(people: List<Person>): Map<String, String> {
    val seen = mutableMapOf<String, Int>()
    fun key(p: Person) = p.name.trim().lowercase()
    val twins = people.filter { !it.isMe }.groupBy(::key).filterValues { l -> l.size > 1 && l.count { it.avatarUrl == null } > 1 }.keys
    return people.associate { p ->
        p.id to when {
            p.isMe -> p.name + tr(" (انت)", " (you)")
            key(p) in twins -> { val n = (seen[key(p)] ?: 0) + 1; seen[key(p)] = n; "${p.name.trim()} $n" }
            else -> p.name
        }
    }
}
