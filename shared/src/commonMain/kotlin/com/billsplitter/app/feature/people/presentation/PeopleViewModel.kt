/**
 * PeopleViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.people.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.bill.domain.usecase.AddPersonUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ObserveBillUseCase
import com.billsplitter.app.feature.bill.domain.usecase.RemovePersonUseCase
import kotlinx.coroutines.launch

class PeopleViewModel(
    private val observeBill: ObserveBillUseCase,
    private val addPerson: AddPersonUseCase,
    private val removePerson: RemovePersonUseCase,
    private val markMe: com.billsplitter.app.feature.bill.domain.usecase.MarkMeUseCase,
) : BaseViewModel<PeopleIntent, PeopleUiState, PeopleUiEffect>(PeopleUiState()) {

    init {
        viewModelScope.launch { observeBill().collect { bill -> setState { copy(people = bill.people) } } }
    }

    override fun onIntent(intent: PeopleIntent) {
        when (intent) {
            is PeopleIntent.NameChanged -> setState { copy(nameInput = intent.text) }
            PeopleIntent.AddClicked -> add()
            is PeopleIntent.RemoveClicked -> removePerson(intent.id)
            is PeopleIntent.MeClicked -> markMe(intent.id)
            PeopleIntent.NextClicked ->
                if (uiState.value.people.isEmpty()) sendEffect(PeopleUiEffect.Ui.ShowMessage(tr("أضف شخص واحد على الأقل", "Add at least one person")))
                else sendEffect(PeopleUiEffect.Navigation.ToAssign)
            PeopleIntent.BackClicked -> sendEffect(PeopleUiEffect.Navigation.NavigateBack)
        }
    }

    private fun add() {
        val name = uiState.value.nameInput
        if (name.isBlank()) return
        if (addPerson(name)) setState { copy(nameInput = "") }
        else sendEffect(PeopleUiEffect.Ui.ShowMessage(tr("الاسم ده موجود بالفعل", "This name already exists")))
    }
}
