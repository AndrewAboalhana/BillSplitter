/**
 * ToggleAssignmentUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.unitKey
import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class ToggleAssignmentUseCase(private val repository: BillRepository) {
    operator fun invoke(itemId: String, personId: String) = repository.update { bill ->
        val cur = bill.assignments[itemId].orEmpty()
        val next = if (personId in cur) cur - personId else cur + personId
        // Whole-line toggle leaves per-unit mode (drops the unit keys).
        bill.copy(assignments = bill.assignments.filterKeys { !it.startsWith("$itemId#") } + (itemId to next))
    }
}

/**
 * Toggle [personId] on unit [k] of a multi-unit line. The first unit toggle switches the line to per-unit mode
 * (its whole-line assignment is dropped, so nobody is counted twice).
 */
class ToggleUnitAssignmentUseCase(private val repository: BillRepository) {
    operator fun invoke(itemId: String, k: Int, personId: String) = repository.update { bill ->
        val key = com.billsplitter.app.feature.bill.domain.model.unitKey(itemId, k)
        val cur = bill.assignments[key].orEmpty()
        val next = if (personId in cur) cur - personId else cur + personId
        bill.copy(assignments = (bill.assignments - itemId) + (key to next))
    }
}

/** Per-unit line → split every unit on everyone ([all]) or go back to one whole-line split ([all] = false: cleared). */
class ResetUnitsUseCase(private val repository: BillRepository) {
    operator fun invoke(itemId: String, everyone: Boolean) = repository.update { bill ->
        val base = bill.assignments.filterKeys { !it.startsWith("$itemId#") }
        bill.copy(assignments = if (everyone) base + (itemId to bill.people.map { it.id }.toSet()) else base - itemId)
    }
}

/**
 * Group item split. The unit rows open showing who is on the whole line, so the first change to one unit starts from
 * those people on every unit instead of from nobody.
 */
class ToggleSeededUnitUseCase(private val repository: BillRepository) {
    operator fun invoke(itemId: String, k: Int, personId: String) = repository.update { bill ->
        val item = bill.items.firstOrNull { it.id == itemId } ?: return@update bill
        val units = if (bill.isPerUnit(item)) (0 until item.qty).associate { unitKey(itemId, it) to bill.unitPeople(item, it) }
        else (0 until item.qty).associate { unitKey(itemId, it) to bill.assignments[itemId].orEmpty() }
        val cur = units[unitKey(itemId, k)] ?: return@update bill
        val next = if (personId in cur) cur - personId else cur + personId
        bill.copy(assignments = bill.assignments.filterKeys { it != itemId && !it.startsWith("$itemId#") } + units + (unitKey(itemId, k) to next))
    }
}

/** Back from unit-by-unit to one split: everyone who was on any unit stays on the line. */
class MergeUnitsUseCase(private val repository: BillRepository) {
    operator fun invoke(itemId: String) = repository.update { bill ->
        val item = bill.items.firstOrNull { it.id == itemId } ?: return@update bill
        val who = bill.peopleOn(item)
        bill.copy(assignments = bill.assignments.filterKeys { it != itemId && !it.startsWith("$itemId#") } + (itemId to who))
    }
}

/** "الكل" on a line: everyone, or nobody when everyone was already on it. */
class ToggleEveryoneUseCase(private val repository: BillRepository) {
    operator fun invoke(itemId: String) = repository.update { bill ->
        val all = bill.people.map { it.id }.toSet()
        val next = if (bill.assignments[itemId].orEmpty().containsAll(all)) emptySet() else all
        bill.copy(assignments = bill.assignments.filterKeys { !it.startsWith("$itemId#") } + (itemId to next))
    }
}
