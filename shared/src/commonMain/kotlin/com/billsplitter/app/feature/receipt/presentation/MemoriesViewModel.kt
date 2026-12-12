/**
 * MemoriesViewModel
 *
 * Loads memories (Pro-aware), opens a tile, deletes with confirmation; back closes an open tile first.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.pro.domain.usecase.ObserveProStateUseCase
import com.billsplitter.app.feature.receipt.domain.usecase.DeleteMemoryUseCase
import com.billsplitter.app.feature.receipt.domain.usecase.ListMemoriesUseCase
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MemoriesViewModel(
    observePro: ObserveProStateUseCase,
    private val listMemories: ListMemoriesUseCase,
    private val deleteMemory: DeleteMemoryUseCase,
    private val localFiles: com.billsplitter.app.core.platform.LocalFiles,
) : BaseViewModel<MemoriesIntent, MemoriesUiState, MemoriesUiEffect>(MemoriesUiState()) {

    init {
        viewModelScope.launch {
            observePro().map { it.isPro }.distinctUntilChanged().collect { pro ->
                setState { copy(isPro = pro) }
                load()
            }
        }
    }

    override fun onIntent(intent: MemoriesIntent) {
        when (intent) {
            MemoriesIntent.Refresh -> viewModelScope.launch { load() }
            is MemoriesIntent.Opened -> setState { copy(openId = intent.id, openPhoto = localFiles.read(memoryPhotoName(intent.id))) }
            MemoriesIntent.Closed -> setState { copy(openId = null, openPhoto = null) }
            is MemoriesIntent.DeleteClicked -> setState { copy(confirmDeleteId = intent.id) }
            MemoriesIntent.DeleteCancelled -> setState { copy(confirmDeleteId = null) }
            MemoriesIntent.DeleteConfirmed -> {
                val id = uiState.value.confirmDeleteId ?: return
                setState { copy(confirmDeleteId = null, openId = null) }
                viewModelScope.launch { deleteMemory(id).onSuccess { localFiles.delete(memoryPhotoName(id)); load() }.onFailure { e -> setState { copy(errorMessage = e.toUserMessage()) } } }
            }
            MemoriesIntent.UpgradeClicked -> sendEffect(MemoriesUiEffect.Navigation.ToPro)
            MemoriesIntent.BackClicked -> if (uiState.value.openId != null) setState { copy(openId = null) } else sendEffect(MemoriesUiEffect.Navigation.NavigateBack)
        }
    }

    private suspend fun load() {
        setState { copy(isLoading = !loaded, errorMessage = null) }
        listMemories()
            .onSuccess { list -> setState { copy(isLoading = false, loaded = true, memories = list) } }
            .onFailure { e -> setState { copy(isLoading = false, loaded = true, errorMessage = e.toUserMessage()) } }
    }
}
