/**
 * HomeWidgetState — what the Home Screen widgets draw: words already in the app's language, kept on the phone so a widget still shows something offline.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class HomeWidgetState(
    /** Null = nobody signed in, no home yet, or the features are closed. */
    val groupId: String? = null, val name: String = "", val rtl: Boolean = true,
    val shoppingOn: Boolean = false, val billsOn: Boolean = false,
    /** "بيتنا، فاضل 3 حاجات" */ val listLine: String = "", val count: Int = 0, val items: List<Item> = emptyList(),
    /** Who is out buying now: title + hint; empty = nobody. */ val trip: String = "", val tripHint: String = "",
    val billsLine: String = "", val bills: List<Bill> = emptyList(),
) {
    @Serializable
    data class Item(val id: String, val key: String, val name: String, val amount: String)

    /** [amount] is empty when amounts are hidden or not known yet. */
    @Serializable
    data class Bill(val id: String, val kind: String, val title: String, val whenText: String, val soon: Boolean, val late: Boolean, val amount: String, val people: String, val mine: Boolean)
}
