/**
 * UnderstandItemsUseCase — asks the AI only about the lines the phone couldn't place, and only after the person agreed. Answers are kept while the app is open,
 * so typing on doesn't ask (or cost) again; what is then added is taught to the home, so next time the phone knows it by itself.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.usecase

import com.billsplitter.app.feature.household.domain.model.CatalogItem
import com.billsplitter.app.feature.household.domain.model.Measure
import com.billsplitter.app.feature.household.domain.model.Understood
import com.billsplitter.app.feature.household.domain.repository.ShoppingRepository

class UnderstandItemsUseCase(private val repository: ShoppingRepository) {
    private val known = HashMap<String, List<Understood>>()

    /** Lines still worth asking about. */
    fun unknown(found: List<ParsedItem>): List<String> = found.filter { it.key == null && it.heard == null && it.text !in known }.map { it.text }.distinct().take(MAX)

    suspend operator fun invoke(groupId: String, found: List<ParsedItem>): Result<Unit> {
        val lines = unknown(found); if (lines.isEmpty()) return Result.success(Unit)
        return repository.understand(groupId, lines).map { answers -> lines.forEachIndexed { i, l -> known[l] = answers.filter { it.line == i } } }
    }

    /** Puts the answers in place of the unknown lines. A line the AI had nothing for stays as it was written. */
    fun merge(found: List<ParsedItem>, item: (key: String) -> CatalogItem?): List<ParsedItem> = found.flatMap { p ->
        val answers = known[p.text].takeIf { p.key == null }.orEmpty()
        if (answers.isEmpty()) listOf(p) else answers.map { u ->
            val i = u.key?.let(item); val quantity = if (i != null && p.quantity == Measure.Pieces.defaultQuantity) i.measure.defaultQuantity else p.quantity
            p.copy(key = i?.key, text = if (i == null) u.name else p.text, quantity = quantity, note = listOf(p.note, u.note).filter { it.isNotBlank() }.joinToString(" ").take(120), place = u.place, heard = p.text.takeIf { answers.size == 1 && u.note.isBlank() } ?: "")
        }
    }

    private companion object { const val MAX = 15 }
}
