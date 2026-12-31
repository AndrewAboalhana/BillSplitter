/**
 * HomeTabs — "Expenses / Shopping / Bills" inside a home group, with how many things are waiting on each.
 *
 * [HomeTabsHost] loads the numbers for the open group and is what the group screen puts at its top; [HomeTabs] only draws.
 * A group that is not a home shows one row to turn it on instead ([HomeTabsHost] on the expenses tab).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.LocalFeatureTag
import com.billsplitter.app.core.ui.SettingsRow
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.feature.update.domain.model.Flags
import org.koin.compose.viewmodel.koinViewModel

enum class HomeTab { Expenses, Shopping, Bills }

internal data class HomeTabsInfo(val shopping: Boolean, val bills: Boolean, val shopCount: Int = 0, val billCount: Int = 0)

@Composable
fun HomeTabsHost(onSelect: (HomeTab) -> Unit, viewModel: HomeTabsViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.onIntent(HomeTabsIntent.Refresh) }
    val info = uiState.info ?: return
    if (uiState.isHome) HomeTabs(info, HomeTab.Expenses, onSelect)
    else if (uiState.known) SplitCard(padding = 8.dp) {
        SettingsRow(
            AppIcon.Home, tr("ده جروب البيت؟", "Is this your home group?"), if (info.shopping) tr("ليستة طلبات واحدة للكل، وفواتير البيت", "One shopping list for everyone, and home bills") else tr("فواتير البيت ومواعيدها", "Home bills and their dates"),
            LocalFeatureTag.current(if (info.shopping) Flags.HOME_SHOPPING else Flags.HOME_BILLS),
        ) { onSelect(if (info.shopping) HomeTab.Shopping else HomeTab.Bills) }
    }
}

@Composable
internal fun HomeTabs(info: HomeTabsInfo, selected: HomeTab, onSelect: (HomeTab) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(CircleShape).background(AppColors.Card).border(1.dp, AppColors.Hair, CircleShape).padding(4.dp)) {
        HomeTab.entries.filter { it == HomeTab.Expenses || (it == HomeTab.Shopping && info.shopping) || (it == HomeTab.Bills && info.bills) }.forEach { tab ->
            val on = tab == selected
            val count = when (tab) { HomeTab.Expenses -> 0; HomeTab.Shopping -> info.shopCount; HomeTab.Bills -> info.billCount }
            Row(
                Modifier.weight(1f).height(44.dp).clip(CircleShape).background(if (on) AppColors.Action else Color.Transparent).clickable(role = Role.Tab) { if (!on) onSelect(tab) }.semantics { this.selected = on }.padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    when (tab) { HomeTab.Expenses -> tr("المصروفات", "Expenses"); HomeTab.Shopping -> tr("هات معاك", "Shopping"); HomeTab.Bills -> tr("الفواتير", "Bills") },
                    style = sub(14).copy(color = if (on) AppColors.OnAction else AppColors.Text2, fontWeight = FontWeight.SemiBold), maxLines = 1,
                )
                if (count > 0) Box(Modifier.height(22.dp).widthIn(min = 22.dp).clip(CircleShape).background(AppColors.LogoInk).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                    Text(if (count > 99) "99+" else "$count", style = sub(12).copy(color = AppColors.Action, fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}
