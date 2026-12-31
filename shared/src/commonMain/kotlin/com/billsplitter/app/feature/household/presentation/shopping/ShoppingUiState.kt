/**
 * ShoppingUiState — everything «هات معاك» draws. [list] already carries changes that are still on their way to the server.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.shopping

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.household.domain.model.CatalogItem
import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.model.HomePerson
import com.billsplitter.app.feature.household.domain.model.ShopItem
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.ShopSection
import com.billsplitter.app.feature.household.domain.model.ShoppingList
import com.billsplitter.app.feature.household.domain.usecase.ParsedItem
import com.billsplitter.app.feature.household.presentation.Face
import com.billsplitter.app.feature.household.presentation.HomeToast
import com.billsplitter.app.feature.household.presentation.Picture

internal enum class ShopView { Grid, List, Trip }

internal sealed interface ShopSheet {
    data class Details(val key: String) : ShopSheet
    data class Write(val text: String = "", val found: List<ParsedItem> = emptyList()) : ShopSheet
    data class NewItem(val name: String, val place: ShopPlace = ShopPlace.Grocery, val photo: ByteArray? = null) : ShopSheet
    data class Where(val places: Set<ShopPlace>) : ShopSheet
    data class Missing(val itemId: String, val swaps: List<CatalogItem>, val picked: String?) : ShopSheet
    data class Cost(val amount: String = "") : ShopSheet
}

internal data class ShoppingUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    val catalog: HomeCatalog? = null,
    val list: ShoppingList? = null,
    /** Photos of the home's own items. */
    val photos: Map<String, ByteArray> = emptyMap(),
    val view: ShopView = ShopView.Grid,
    /** null = "usuals". */
    val section: ShopSection? = null,
    val query: String = "",
    /** The shelf or the search result on screen. */
    val shelf: List<CatalogItem> = emptyList(),
    /** The search text read as a sentence ("نص كيلو جبنة وبيض"); empty when it is just a name. */
    val sentence: List<ParsedItem> = emptyList(),
    /** Item with the quick amounts open. */
    val quick: String? = null,
    val sheet: ShopSheet? = null,
    val toast: HomeToast? = null,
    val isBusy: Boolean = false,
    val urgentEnabled: Boolean = false,
    val suggestEnabled: Boolean = false,
    val voiceEnabled: Boolean = false,
    /** "Probably run out" card closed for now. */
    val dueHidden: Boolean = false,
) : BaseUiState {
    fun item(key: String): CatalogItem? = catalog?.get(key) ?: list?.own?.firstOrNull { it.key == key }
    fun picture(key: String): Picture {
        val i = item(key)
        return if (i == null || i.art.isEmpty()) Picture(catalog?.get(PLACEHOLDER)?.art.orEmpty(), "#E2AE6C", photos[key]) else Picture(i.art, i.tint)
    }
    val open: List<ShopItem> get() = list?.open.orEmpty()
    /** What I am out to buy: open items of my places + the ones already in the bag. */
    val tripItems: List<ShopItem> get() = list?.let { l -> l.myTrip?.let { t -> l.items.filter { it.place in t.places && (!it.got || it.tripId == t.id) } } }.orEmpty()
    val due: List<CatalogItem> get() = if (!suggestEnabled || dueHidden) emptyList() else list?.let { l -> l.due.filter { l.onList(it) == null }.mapNotNull(::item).take(4) }.orEmpty()
    val writable: Boolean get() = list?.writable == true

    private companion object { const val PLACEHOLDER = "crackers" }
}

internal fun HomePerson.face() = Face(userId, name, avatarUrl)

/** "حاجة واحدة", "حاجتين", "3 حاجات", "12 حاجة". */
internal fun thingsLabel(n: Int): String = when { n == 1 -> tr("حاجة واحدة", "1 thing"); n == 2 -> tr("حاجتين", "2 things"); n <= 10 -> tr("$n حاجات", "$n things"); else -> tr("$n حاجة", "$n things") }
