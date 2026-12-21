/**
 * PeopleViewModel — "مين معاك؟".
 *
 * - Bill people come from BillRepository (observed, never copied).
 * - "ده أنا" marks one person as the user (MarkMeUseCase).
 * - Pro: saved names load whenever the account or Pro status changes; adding a name while Pro remembers it;
 *   tapping a saved chip adds it. Lapsed Pro → names come back locked (blurred) with a renew button (→ Pro).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.people.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.bill.domain.usecase.AddPersonUseCase
import com.billsplitter.app.feature.bill.domain.usecase.MarkMeUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ObserveBillUseCase
import com.billsplitter.app.feature.bill.domain.usecase.RemovePersonUseCase
import com.billsplitter.app.feature.pro.domain.usecase.DeleteSavedPersonUseCase
import com.billsplitter.app.feature.pro.domain.usecase.ListSavedPeopleUseCase
import com.billsplitter.app.feature.pro.domain.usecase.ObserveProStateUseCase
import com.billsplitter.app.feature.pro.domain.usecase.SaveSavedPersonUseCase
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class PeopleViewModel(
    private val observeBill: ObserveBillUseCase,
    private val addPerson: AddPersonUseCase,
    private val removePerson: RemovePersonUseCase,
    private val markMe: MarkMeUseCase,
    observePro: ObserveProStateUseCase,
    observeUser: ObserveAuthUserUseCase,
    private val listSaved: ListSavedPeopleUseCase,
    private val saveSaved: SaveSavedPersonUseCase,
    private val deleteSaved: DeleteSavedPersonUseCase,
) : BaseViewModel<PeopleIntent, PeopleUiState, PeopleUiEffect>(PeopleUiState()) {

    init {
        viewModelScope.launch { observeBill().collect { bill -> setState { copy(people = bill.people) } } }
        viewModelScope.launch {
            observePro().map { it.isPro }.distinctUntilChanged().collect { pro -> setState { copy(isPro = pro) }; loadSaved() }
        }
        viewModelScope.launch {
            observeUser().map { it?.id }.distinctUntilChanged().collect { id -> if (id == null) setState { copy(saved = emptyList()) } else loadSaved() }
        }
    }

    override fun onIntent(intent: PeopleIntent) {
        when (intent) {
            is PeopleIntent.NameChanged -> setState { copy(nameInput = intent.text) }
            PeopleIntent.AddClicked -> add()
            is PeopleIntent.RemoveClicked -> removePerson(intent.id)
            is PeopleIntent.MeClicked -> markMe(intent.id)
            is PeopleIntent.SavedClicked -> useSaved(intent.id)
            is PeopleIntent.SavedRemoved -> viewModelScope.launch { deleteSaved(intent.id).onSuccess { loadSaved() } }
            PeopleIntent.UnlockClicked -> sendEffect(PeopleUiEffect.Navigation.ToPro)
            PeopleIntent.NextClicked ->
                if (uiState.value.people.isEmpty()) sendEffect(PeopleUiEffect.Ui.ShowMessage(tr("أضف شخص واحد على الأقل", "Add at least one person")))
                else sendEffect(PeopleUiEffect.Navigation.ToAssign)
            PeopleIntent.BackClicked -> sendEffect(PeopleUiEffect.Navigation.NavigateBack)
        }
    }

    /** Best effort: signed-out / offline users just see no saved names. */
    private suspend fun loadSaved() {
        listSaved().onSuccess { list -> setState { copy(saved = list) } }
    }

    private fun add() {
        val name = uiState.value.nameInput
        if (name.isBlank()) return
        if (addPerson(name)) {
            setState { copy(nameInput = "") }
            if (uiState.value.isPro) viewModelScope.launch { saveSaved(name).onSuccess { loadSaved() } }
        } else sendEffect(PeopleUiEffect.Ui.ShowMessage(tr("الاسم ده موجود بالفعل", "This name already exists")))
    }

    private fun useSaved(id: String) {
        val name = uiState.value.saved.firstOrNull { it.id == id && !it.locked }?.name ?: return
        if (!addPerson(name)) sendEffect(PeopleUiEffect.Ui.ShowMessage(tr("الاسم ده موجود بالفعل", "This name already exists")))
    }
}
