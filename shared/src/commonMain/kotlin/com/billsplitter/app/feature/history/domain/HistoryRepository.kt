/**
 * HistoryRepository
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.history.domain

import com.billsplitter.app.feature.history.domain.model.HistoryEntry
import kotlinx.coroutines.flow.StateFlow

interface HistoryRepository {
    /** Newest first. */
    val entries: StateFlow<List<HistoryEntry>>
    fun add(entry: HistoryEntry)
    fun clear()
    /** Delete one bill. */
    fun remove(id: Long)
    /** Put a deleted bill back in its place (newest first). */
    fun restore(entry: HistoryEntry)
}
