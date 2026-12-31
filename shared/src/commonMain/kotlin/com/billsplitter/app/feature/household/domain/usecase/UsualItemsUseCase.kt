/**
 * UsualItemsUseCase — the first shelf: what this home buys most, filled up with everyday basics, then its own items and whatever else is on the list.
 * The order never changes while tapping, so nothing jumps under a finger.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.usecase

import com.billsplitter.app.feature.household.domain.model.CatalogItem
import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.model.ShoppingList

class UsualItemsUseCase {
    operator fun invoke(catalog: HomeCatalog, list: ShoppingList): List<CatalogItem> {
        val own = list.own.associateBy { it.key }
        return ((list.usual + BASICS).distinct().take(SHELF) + list.own.map { it.key } + list.open.map { it.key }).distinct().mapNotNull { catalog[it] ?: own[it] }
    }

    private companion object {
        const val SHELF = 21
        val BASICS = listOf(
            "baladi-bread", "milk", "tomatoes", "eggs", "potatoes", "roumy-cheese", "luncheon", "rice", "oil", "bananas", "water", "dish-soap", "cucumber", "onions", "whole-chicken", "sugar", "tea",
            "tissues", "pasta", "yoghurt", "coffee",
        )
    }
}
