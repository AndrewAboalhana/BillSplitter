/**
 * UpdateViewModel — root-scoped. Checks app_config on start (AppRoot, during the splash); the result decides
 * whether the app shows [ForceUpdateScreen] (blocking) or the dismissible "new version" dialog.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.update.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.update.domain.model.UpdateRequirement
import com.billsplitter.app.feature.update.domain.usecase.CheckForUpdateUseCase
import kotlinx.coroutines.launch

class UpdateViewModel(private val check: CheckForUpdateUseCase) :
    BaseViewModel<UpdateIntent, UpdateUiState, UpdateUiEffect>(UpdateUiState()) {

    init { onIntent(UpdateIntent.Check) }

    override fun onIntent(intent: UpdateIntent) {
        when (intent) {
            UpdateIntent.Check -> viewModelScope.launch { val r = check(); setState { copy(requirement = r, checked = true) } }
            UpdateIntent.UpdateClicked -> when (val r = uiState.value.requirement) {
                is UpdateRequirement.Required -> sendEffect(UpdateUiEffect.Ui.OpenUrl(r.storeUrl))
                is UpdateRequirement.Optional -> sendEffect(UpdateUiEffect.Ui.OpenUrl(r.storeUrl))
                UpdateRequirement.None -> Unit
            }
            UpdateIntent.LaterClicked -> setState { copy(optionalDismissed = true) }
        }
    }
}
