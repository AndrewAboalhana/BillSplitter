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

    private var lastCheck = 0L

    init { onIntent(UpdateIntent.Check) }

    private fun refresh() {
        lastCheck = kotlin.time.Clock.System.now().toEpochMilliseconds()
        viewModelScope.launch { val r = check(); setState { copy(requirement = r, checked = true) } }
    }

    override fun onIntent(intent: UpdateIntent) {
        when (intent) {
            UpdateIntent.Check -> refresh()
            // App back in the foreground: re-read the config (at most every 30 s) so switches apply without a restart.
            UpdateIntent.Resumed -> if (kotlin.time.Clock.System.now().toEpochMilliseconds() - lastCheck > 30_000) refresh()
            UpdateIntent.UpdateClicked -> when (val r = uiState.value.requirement) {
                is UpdateRequirement.Required -> sendEffect(UpdateUiEffect.Ui.OpenUrl(r.storeUrl))
                is UpdateRequirement.Optional -> sendEffect(UpdateUiEffect.Ui.OpenUrl(r.storeUrl))
                is UpdateRequirement.Maintenance, UpdateRequirement.None -> Unit
            }
            UpdateIntent.LaterClicked -> setState { copy(optionalDismissed = true) }
        }
    }
}
