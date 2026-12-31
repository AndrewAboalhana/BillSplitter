/**
 * SearchCatalogUseCase — items whose name or other names match, best first: exact, starts with, a later word, inside a word.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.usecase

import com.billsplitter.app.feature.household.domain.model.CatalogItem

class SearchCatalogUseCase {
    operator fun invoke(query: String, items: List<CatalogItem>, limit: Int = 30): List<CatalogItem> {
        val q = normalizeArabic(query).trim(); if (q.isEmpty()) return emptyList()
        return items.mapNotNull { i -> (listOf(i.nameAr, i.nameEn) + i.aliases).minOf { rank(normalizeArabic(it), q) }.takeIf { it < NONE }?.let { it to i } }
            .sortedBy { it.first }.take(limit).map { it.second }
    }

    private fun rank(name: String, q: String): Int = when { name == q -> 0; name.startsWith(q) -> 1; name.contains(" $q") -> 2; q.length > 1 && name.contains(q) -> 3; else -> NONE }
    private companion object { const val NONE = 9 }
}

/** Closest things to buy instead: same shelf, a shared first word ("جبنة") first, then its neighbours. Skips what is already on the list. */
class SuggestSwapsUseCase {
    operator fun invoke(item: CatalogItem, items: List<CatalogItem>, onList: Set<String>, limit: Int = 3): List<CatalogItem> {
        val at = items.indexOfFirst { it.key == item.key }; val word = normalizeArabic(item.nameAr).substringBefore(' ')
        if (item.section == null || at < 0) return emptyList()
        return items.withIndex().filter { (_, o) -> o.section == item.section && o.key != item.key && o.key !in onList }
            .sortedBy { (i, o) -> kotlin.math.abs(i - at) - if (normalizeArabic(o.nameAr).substringBefore(' ') == word) 3 else 0 }.take(limit).map { it.value }
    }
}
