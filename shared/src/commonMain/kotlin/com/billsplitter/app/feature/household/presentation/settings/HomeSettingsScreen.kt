/**
 * HomeSettingsScreen — «بيتنا» in Settings: what sends me a notification, and turning a home back into a normal group.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.SkeletonBox
import com.billsplitter.app.feature.household.presentation.Cta
import com.billsplitter.app.feature.household.presentation.CtaKind
import com.billsplitter.app.feature.household.presentation.Head
import com.billsplitter.app.feature.household.presentation.HomeCard
import com.billsplitter.app.feature.household.presentation.HomeScaffold
import com.billsplitter.app.feature.household.presentation.Line
import com.billsplitter.app.feature.household.presentation.SwitchRow
import com.billsplitter.app.feature.household.presentation.strong
import com.billsplitter.app.feature.household.presentation.sub
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeSettingsScreen(onNavigateBack: () -> Unit) {
    val viewModel: HomeSettingsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effect) { effect -> when (effect) { HomeSettingsUiEffect.Navigation.NavigateBack -> onNavigateBack() } }
    LaunchedEffect(Unit) { viewModel.onIntent(HomeSettingsIntent.Shown) }
    HomeSettingsContent(uiState, viewModel::onIntent)
}

@Composable
internal fun HomeSettingsContent(s: HomeSettingsUiState, onIntent: (HomeSettingsIntent) -> Unit) {
    HomeScaffold(tr("بيتنا", "Home"), { onIntent(HomeSettingsIntent.BackClicked) }, s.toast, { onIntent(HomeSettingsIntent.Dismissed) }) {
        val p = s.prefs
        when {
            p == null && s.errorMessage != null -> {
                EmptyState(AppIcon.WifiOff, tr("مش قادر أفتح الإعدادات", "Can't open the settings"), s.errorMessage)
                Cta(tr("جرّب تاني", "Try again"), { onIntent(HomeSettingsIntent.Shown) }, Modifier.fillMaxWidth().padding(top = 16.dp), CtaKind.Soft)
            }
            p == null -> SkeletonBox(height = 280.dp, radius = 26.dp, modifier = Modifier.padding(top = 20.dp))
            else -> {
                Head(tr("ابعتلي لما", "Notify me when"))
                val rows = buildList<@Composable () -> Unit> {
                    if (s.shoppingOn && s.urgentOn) add { SwitchRow(tr("حد عايز حاجة ضروري", "Someone needs something urgently"), p.urgent, tr("بترن في أي وقت", "Rings at any hour")) { onIntent(HomeSettingsIntent.PrefsChanged(p.copy(urgent = !p.urgent))) } }
                    if (s.shoppingOn) add { SwitchRow(tr("في جديد في الليستة", "There's news on the list"), p.items, tr("حد نازل يشتري، أو بيسأل على حاجة طلبتها", "Someone is going shopping, or asks about your item")) { onIntent(HomeSettingsIntent.PrefsChanged(p.copy(items = !p.items))) } }
                    if (s.billsOn) add { SwitchRow(tr("ميعاد فاتورة قرّب", "A bill is coming up"), p.bills, tr("وتذكيرات البيت ليك", "And reminders from home")) { onIntent(HomeSettingsIntent.PrefsChanged(p.copy(bills = !p.bills))) } }
                    if (s.shoppingOn && s.suggestOn) add { SwitchRow(tr("حاجة غالباً خلصت", "Something has probably run out"), p.suggest, tr("من اللي بتشتروه وكل قد إيه", "From what you buy and how often")) { onIntent(HomeSettingsIntent.PrefsChanged(p.copy(suggest = !p.suggest))) } }
                }
                HomeCard(v = 2.dp) { rows.forEachIndexed { i, row -> if (i > 0) Line(); row() } }
                Text(tr("بالليل كله بيوصل ساكت، ماعدا الضروري", "At night everything arrives silently, except urgent"), style = sub(), modifier = Modifier.padding(start = 4.dp, top = 8.dp))
                if (s.widgetOn && s.billsOn) {
                    Head(tr("الـ widget", "Widget"))
                    HomeCard(v = 2.dp) { SwitchRow(tr("اخفي المبالغ", "Hide amounts"), s.hideAmounts, tr("الفواتير تبان من غير أرقام", "Bills show without numbers")) { onIntent(HomeSettingsIntent.HideAmountsToggled) } }
                }
                if (s.homes.isNotEmpty()) {
                    Head(tr("جروبات البيت", "Home groups"))
                    HomeCard(v = 4.dp) {
                        s.homes.forEachIndexed { i, h ->
                            if (i > 0) Line()
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(h.name, style = strong(), modifier = Modifier.weight(1f))
                                Text(tr("خلّيه جروب عادي", "Make it a normal group"), style = sub(14).copy(color = AppColors.Red), modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onIntent(HomeSettingsIntent.StopClicked(h)) }.padding(horizontal = 6.dp, vertical = 10.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    s.confirmStop?.let { h ->
        ConfirmDialog(
            tr("${h.name} يبقى جروب عادي؟", "Make ${h.name} a normal group?"), tr("«هات معاك» والفواتير هيختفوا عند كل اللي في الجروب. المصروفات زي ما هي.", "Shopping and bills disappear for everyone in the group. Expenses stay as they are."), tr("خلّيه عادي", "Make it normal"),
            { onIntent(HomeSettingsIntent.StopConfirmed) }, { onIntent(HomeSettingsIntent.Dismissed) }, danger = true,
        )
    }
}
