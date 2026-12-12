/**
 * MemoriesUiEffect
 *
 * Memories navigation events (back, Pro).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.presentation

sealed interface MemoriesUiEffect {
    sealed interface Navigation : MemoriesUiEffect {
        data object NavigateBack : Navigation
        data object ToPro : Navigation
    }
}
