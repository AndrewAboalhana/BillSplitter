/**
 * ReplaceItemsUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.repository.BillRepository

/** Replaces all items (after a scan) and clears assignments, since ids change. */
class ReplaceItemsUseCase(private val repository: BillRepository) {
    operator fun invoke(items: List<Pair<String, Double>>) = repository.update { bill ->
        bill.copy(
            items = items.mapIndexed { i, (name, price) -> BillItem("i$i", name.ifBlank { tr("صنف", "Item") }, price) },
            assignments = emptyMap(),
        )
    }
}
