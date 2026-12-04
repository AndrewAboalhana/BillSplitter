package com.billsplitter.app.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.feature.settings.domain.model.AiProvider
import com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** What the header pill shows: ready (green) or "add your API key" (red). */
data class ApiBadge(val ready: Boolean, val text: String) {
    companion object {
        val Missing = ApiBadge(false, "لازم تضيف API Key الأول")
    }
}

/** Read-only view of the AI settings for the app header. App-level, shared by every screen. */
class ApiBadgeViewModel(observeSettings: ObserveSettingsUseCase) : ViewModel() {
    val badge: StateFlow<ApiBadge> = observeSettings()
        .map { s ->
            if (s.hasKey) ApiBadge(true, (if (s.provider == AiProvider.Gemini) "Google Gemini" else "OpenAI") + " — جاهز")
            else ApiBadge.Missing
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ApiBadge.Missing)
}
