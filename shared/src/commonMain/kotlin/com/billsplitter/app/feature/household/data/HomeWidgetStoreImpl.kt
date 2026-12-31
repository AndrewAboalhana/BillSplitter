/**
 * HomeWidgetStoreImpl — the widget's last content and the "hide amounts" choice, in the phone's key-value store.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.data

import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.feature.household.domain.model.HomeWidgetState
import com.billsplitter.app.feature.household.domain.repository.HomeWidgetStore
import kotlinx.serialization.json.Json

class HomeWidgetStoreImpl(private val store: KeyValueStore) : HomeWidgetStore {
    private val json = Json { ignoreUnknownKeys = true }
    override fun read(): HomeWidgetState? = store.getString(STATE)?.let { runCatching { json.decodeFromString(HomeWidgetState.serializer(), it) }.getOrNull() }
    override fun write(state: HomeWidgetState) = store.putString(STATE, json.encodeToString(HomeWidgetState.serializer(), state))
    override fun clear() = store.remove(STATE)
    override var hideAmounts: Boolean
        get() = store.getString(HIDE) == "1"
        set(v) = store.putString(HIDE, if (v) "1" else "0")

    private companion object { const val STATE = "home_widget_state"; const val HIDE = "home_widget_hide_amounts" }
}
