/**
 * HouseholdRepositories — the shipped catalogue, the shared list and the home bills. Every write returns once the server accepted it.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.repository

import com.billsplitter.app.feature.household.domain.model.AddResult
import com.billsplitter.app.feature.household.domain.model.HomeBillDraft
import com.billsplitter.app.feature.household.domain.model.HomeBills
import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.model.HomeOverview
import com.billsplitter.app.feature.household.domain.model.HomePrefs
import com.billsplitter.app.feature.household.domain.model.HomeWidgetState
import com.billsplitter.app.feature.household.domain.model.NudgeTime
import com.billsplitter.app.feature.household.domain.model.PayResult
import com.billsplitter.app.feature.household.domain.model.ShopDraft
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.ShoppingList
import com.billsplitter.app.feature.household.domain.model.Understood
import kotlinx.coroutines.flow.StateFlow

interface HomeCatalogRepository {
    /** Read once from the app's files, then kept. */
    suspend fun catalog(): HomeCatalog
}

interface ShoppingRepository {
    /** My home groups as last loaded; null = not asked yet. */
    val homes: StateFlow<List<HomeOverview>?>
    /** Another account must not see them. */
    fun forget()
    suspend fun setHome(groupId: String, on: Boolean): Result<Unit>
    suspend fun prefs(): Result<HomePrefs>
    suspend fun setPrefs(prefs: HomePrefs): Result<Unit>
    suspend fun overview(): Result<List<HomeOverview>>
    suspend fun list(groupId: String): Result<ShoppingList>
    /** Item key → JPEG bytes. */
    suspend fun photos(groupId: String, keys: List<String>): Result<Map<String, ByteArray>>
    suspend fun add(groupId: String, items: List<ShopDraft>): Result<AddResult>
    suspend fun remove(itemId: String): Result<Unit>
    suspend fun restore(itemId: String): Result<Unit>
    suspend fun setGot(itemId: String, got: Boolean): Result<Unit>
    suspend fun claim(itemId: String, on: Boolean): Result<Unit>
    suspend fun decline(itemId: String): Result<Unit>
    /** [ask] = only propose it to whoever wanted the item. */
    suspend fun swap(itemId: String, with: ShopDraft, ask: Boolean): Result<Unit>
    suspend fun answerSwap(itemId: String, yes: Boolean): Result<Unit>
    /** Returns the new item's key. */
    suspend fun saveOwn(groupId: String, name: String, place: ShopPlace, photo: ByteArray?, key: String?): Result<String>
    suspend fun learnWord(groupId: String, phrase: String, key: String): Result<Unit>
    /** Asks the AI about [lines] (at most 15). Costs a try of today's limit. */
    suspend fun understand(groupId: String, lines: List<String>): Result<List<Understood>>
    suspend fun startTrip(groupId: String, places: List<ShopPlace>, minutes: Int): Result<Unit>
    suspend fun endTrip(tripId: String, cents: Long?, split: Boolean): Result<Unit>
    suspend fun answerSuggestion(groupId: String, keys: List<String>, stillHave: Boolean): Result<Unit>
}

interface HomeBillsRepository {
    suspend fun bills(groupId: String): Result<HomeBills>
    suspend fun save(groupId: String, bill: HomeBillDraft): Result<Unit>
    suspend fun remove(billId: String, undo: Boolean): Result<Unit>
    suspend fun claim(billId: String, cycle: Int, on: Boolean): Result<Unit>
    /** [cycle] = the one on screen: an old screen can't pay the next month. */
    suspend fun pay(billId: String, cycle: Int, cents: Long, split: Boolean, memberId: String? = null): Result<PayResult>
    suspend fun nudge(billId: String, time: NudgeTime, polite: Boolean): Result<Unit>
}

/** What the widgets showed last, and how. Stays on this phone. */
interface HomeWidgetStore {
    fun read(): HomeWidgetState?
    fun write(state: HomeWidgetState)
    fun clear()
    /** Amounts off the Home Screen: anyone can see it over a shoulder. */
    var hideAmounts: Boolean
}
