/**
 * ShoppingList — «هات معاك» of one home, as the server returns it.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.model

import com.billsplitter.app.core.i18n.tr

data class HomePerson(val userId: String, val name: String, val avatarUrl: String?, val isMe: Boolean)

data class ShopItem(
    val id: String, val key: String, val nameAr: String, val nameEn: String, val place: ShopPlace, val quantity: Quantity, val note: String = "",
    val urgent: Boolean = false, val weekly: Boolean = false, val addedBy: String? = null, val claimedBy: String? = null, val got: Boolean = false,
) { val name: String get() = tr(nameAr, nameEn) }

data class ShopTrip(val id: String, val userId: String, val isMine: Boolean, val places: List<ShopPlace>)

data class ShoppingList(
    val isHome: Boolean, val writable: Boolean, val items: List<ShopItem> = emptyList(), val own: List<CatalogItem> = emptyList(), val trips: List<ShopTrip> = emptyList(),
    /** Most bought first. */
    val usual: List<String> = emptyList(),
    /** Usually run out by now. */
    val due: List<String> = emptyList(),
    /** Words this home taught the app: phrase → item key. */
    val words: Map<String, String> = emptyMap(), val people: List<HomePerson> = emptyList(),
) {
    val open: List<ShopItem> get() = items.filter { !it.got }
    val myTrip: ShopTrip? get() = trips.firstOrNull { it.isMine }
    fun onList(key: String): ShopItem? = items.firstOrNull { it.key == key && !it.got }
    fun person(userId: String?): HomePerson? = people.firstOrNull { it.userId == userId }
}

/** What the app sends to add or change an item. */
data class ShopDraft(val item: CatalogItem, val quantity: Quantity, val note: String? = null, val urgent: Boolean? = null, val weekly: Boolean? = null)

data class AddResult(val added: Int, val urgentCapped: Boolean)
