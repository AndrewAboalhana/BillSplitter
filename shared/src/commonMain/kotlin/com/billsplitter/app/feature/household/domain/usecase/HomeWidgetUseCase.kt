/**
 * HomeWidgetUseCase — loads and keeps the widget's content. The network is used only when a widget is really on the phone's screen (the caller checks).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.usecase

import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.groupedCents
import com.billsplitter.app.feature.household.domain.model.BillPerson
import com.billsplitter.app.feature.household.domain.model.HomeBills
import com.billsplitter.app.feature.household.domain.model.HomeOverview
import com.billsplitter.app.feature.household.domain.model.HomeWidgetState
import com.billsplitter.app.feature.household.domain.model.ShoppingList
import com.billsplitter.app.feature.household.domain.model.label
import com.billsplitter.app.feature.household.domain.model.peopleLine
import com.billsplitter.app.feature.household.domain.model.thingsLabel
import com.billsplitter.app.feature.household.domain.model.whenLabel
import com.billsplitter.app.feature.household.domain.repository.HomeBillsRepository
import com.billsplitter.app.feature.household.domain.repository.HomeCatalogRepository
import com.billsplitter.app.feature.household.domain.repository.HomeWidgetStore
import com.billsplitter.app.feature.household.domain.repository.ShoppingRepository

class HomeWidgetUseCase(private val shopping: ShoppingRepository, private val bills: HomeBillsRepository, private val catalog: HomeCatalogRepository, private val store: HomeWidgetStore) {
    fun cached(): HomeWidgetState = store.read() ?: HomeWidgetState()

    fun forget() = store.clear()

    /** A failed request keeps the last content. */
    suspend fun refresh(shoppingOn: Boolean, billsOn: Boolean): HomeWidgetState {
        if (!shoppingOn && !billsOn) return HomeWidgetState().also { store.write(it) }
        val home = shopping.overview().getOrElse { return cached() }.firstOrNull() ?: return HomeWidgetState().also { store.write(it) }
        val list = if (shoppingOn) shopping.list(home.groupId).getOrElse { return cached() } else null
        val due = if (billsOn) bills.bills(home.groupId).getOrElse { return cached() } else null
        return widgetState(home, list, due, store.hideAmounts) { kind, name -> catalog.catalog().bill(kind)?.let { k -> if (name == k.nameAr || name == k.nameEn) k.name else name } ?: name }.also { store.write(it) }
    }

    /** Ticked on the widget: gone from it at once, then told to the server. */
    suspend fun got(itemId: String): Result<Unit> {
        val s = cached(); val items = s.items.filter { it.id != itemId }; if (items.size == s.items.size) return Result.success(Unit)
        val n = (s.count - 1).coerceAtLeast(0)
        store.write(s.copy(items = items, count = n, listLine = listLine(s.name, n)))
        return shopping.setGot(itemId, true).onFailure { store.write(s) }
    }

}

private fun listLine(home: String, n: Int) = if (n == 0) home else tr("$home، فاضل ${thingsLabel(n)}", "$home, ${thingsLabel(n)} left")

internal suspend fun widgetState(home: HomeOverview, list: ShoppingList?, bills: HomeBills?, hideAmounts: Boolean, title: suspend (kind: String, name: String) -> String): HomeWidgetState {
    val open = list?.open.orEmpty().sortedByDescending { it.urgent }; val trip = list?.trips?.firstOrNull { !it.isMine }?.let { list.person(it.userId)?.name }
    val code = bills?.currency ?: home.currency; val money: (Long) -> String = { "${it.groupedCents()} ${if (code == "EGP") tr("ج.م", "EGP") else code}" }
    return HomeWidgetState(
        home.groupId, home.name, I18n.isRtl, list != null, bills != null, listLine(home.name, open.size), open.size,
        open.take(4).map { HomeWidgetState.Item(it.id, it.key, it.name, it.quantity.label()) },
        trip?.let { tr("$it بيشتري دلوقتي", "$it is shopping now") }.orEmpty(), if (trip != null) tr("لو ناقصك حاجة ضيفها", "Add anything you need") else "",
        when { bills == null -> ""; hideAmounts -> tr("المبالغ مخفية", "Amounts are hidden"); bills.leftCents > 0 -> tr("فاضل ${money(bills.leftCents)} الشهر ده", "${money(bills.leftCents)} left this month"); else -> home.name },
        bills?.bills.orEmpty().take(2).map { b ->
            HomeWidgetState.Bill(
                b.id, b.kind, title(b.kind, b.name), whenLabel(b.daysLeft), b.daysLeft < 2, b.daysLeft < 0, if (hideAmounts) "" else b.cents?.let(money).orEmpty(),
                peopleLine(b.people.mapNotNull { id -> bills?.member(id)?.let { BillPerson(it.name, it.isMe) } }, b.shared, b.paid.size, bills?.member(b.claimedBy)?.let { BillPerson(it.name, it.isMe) }),
                b.isMine(bills?.me?.id) && b.daysLeft < 28,
            )
        },
    )
}
