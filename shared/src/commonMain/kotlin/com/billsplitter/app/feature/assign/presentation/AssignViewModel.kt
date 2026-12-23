/**
 * AssignViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.assign.presentation

import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.bill.domain.usecase.editedLinePrice
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.bill.domain.usecase.AssignAllToEveryoneUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ObserveBillUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ToggleAssignmentUseCase
import kotlinx.coroutines.launch

class AssignViewModel(
    private val observeBill: ObserveBillUseCase,
    private val toggleAssignment: ToggleAssignmentUseCase,
    private val assignAll: AssignAllToEveryoneUseCase,
    private val toggleUnit: com.billsplitter.app.feature.bill.domain.usecase.ToggleUnitAssignmentUseCase,
    private val resetUnits: com.billsplitter.app.feature.bill.domain.usecase.ResetUnitsUseCase,
    private val calculateShares: com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase,
    private val toggleSeededUnit: com.billsplitter.app.feature.bill.domain.usecase.ToggleSeededUnitUseCase,
    private val mergeUnits: com.billsplitter.app.feature.bill.domain.usecase.MergeUnitsUseCase,
    private val toggleEveryone: com.billsplitter.app.feature.bill.domain.usecase.ToggleEveryoneUseCase,
    private val addItem: com.billsplitter.app.feature.bill.domain.usecase.AddItemUseCase,
    private val updateItem: com.billsplitter.app.feature.bill.domain.usecase.UpdateItemUseCase,
    private val removeItem: com.billsplitter.app.feature.bill.domain.usecase.RemoveItemUseCase,
) : BaseViewModel<AssignIntent, AssignUiState, AssignUiEffect>(AssignUiState()) {

    init {
        viewModelScope.launch {
            observeBill().collect { bill ->
                setState {
                    val stillThere = bill.people.any { it.id == activePersonId }
                    copy(
                        bill = bill, activePersonId = if (stillThere) activePersonId else bill.people.firstOrNull()?.id,
                        // Item ids start over with every receipt: open rows must not carry over to the next one.
                        expanded = if (bill.items.isEmpty()) emptySet() else expanded,
                        editor = if (bill.items.isEmpty() && editor?.item != null) null else editor,
                        shares = calculateShares(bill).associate { it.person.id to it.total },
                    )
                }
            }
        }
    }

    override fun onIntent(intent: AssignIntent) {
        when (intent) {
            is AssignIntent.PersonSelected -> setState { copy(activePersonId = intent.personId) }
            is AssignIntent.ItemClicked -> uiState.value.activePersonId?.let { toggleAssignment(intent.itemId, it) }
            AssignIntent.SplitAllClicked -> assignAll()
            is AssignIntent.ItemExpandToggled -> setState { copy(expanded = if (intent.itemId in expanded) expanded - intent.itemId else expanded + intent.itemId) }
            is AssignIntent.UnitPersonToggled -> toggleSeededUnit(intent.itemId, intent.k, intent.personId)
            is AssignIntent.UnitClicked -> uiState.value.activePersonId?.let { toggleUnit(intent.itemId, intent.k, it) }
            is AssignIntent.UnitsReset -> resetUnits(intent.itemId, intent.everyone)
            is AssignIntent.ItemPersonToggled -> toggleAssignment(intent.itemId, intent.personId)
            is AssignIntent.EveryoneToggled -> toggleEveryone(intent.itemId)
            is AssignIntent.UnitsMerged -> { mergeUnits(intent.itemId); setState { copy(expanded = expanded - intent.itemId) } }
            is AssignIntent.EditorOpened -> setState { copy(editor = ItemEditor(bill.items.firstOrNull { it.id == intent.itemId })) }
            AssignIntent.EditorDismissed -> setState { copy(editor = null) }
            is AssignIntent.EditorSaved -> saveItem(intent)
            AssignIntent.EditorDeleted -> { uiState.value.editor?.item?.let { removeItem(it.id) }; setState { copy(editor = null) } }
            AssignIntent.NextClicked -> sendEffect(AssignUiEffect.Navigation.ToSummary)
            AssignIntent.BackClicked -> sendEffect(AssignUiEffect.Navigation.NavigateBack)
        }
    }

    /** Name, quantity and price only: whoever was on the item stays on it. */
    private fun saveItem(e: AssignIntent.EditorSaved) {
        val editor = uiState.value.editor ?: return
        val price = editedLinePrice(editor.item, e.unitPriceText, e.qty)
        val error = when {
            e.name.isBlank() -> tr("اكتب اسم الصنف", "Enter the item name")
            e.unitPriceText.isBlank() || price <= 0.0 -> tr("أدخل سعر صحيح", "Enter a valid price")
            else -> null
        }
        if (error != null) { setState { copy(editor = editor.copy(error = error)) }; return }
        if (editor.item == null) addItem(e.name, price, e.qty) else updateItem(editor.item.id, e.name.trim(), price, e.qty)
        setState { copy(editor = null) }
    }
}
