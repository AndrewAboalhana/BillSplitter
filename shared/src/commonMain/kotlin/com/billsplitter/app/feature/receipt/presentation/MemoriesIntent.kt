/**
 * MemoriesIntent
 *
 * User actions on Memories (refresh, open/close tile, delete flow, renew, back).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.presentation

sealed interface MemoriesIntent {
    data object Refresh : MemoriesIntent
    /** Tile tapped → full receipt sheet; closed by back/close. */
    data class Opened(val id: String) : MemoriesIntent
    data object Closed : MemoriesIntent
    data class DeleteClicked(val id: String) : MemoriesIntent
    data object DeleteConfirmed : MemoriesIntent
    data object DeleteCancelled : MemoriesIntent
    data object UpgradeClicked : MemoriesIntent
    data object BackClicked : MemoriesIntent
}
