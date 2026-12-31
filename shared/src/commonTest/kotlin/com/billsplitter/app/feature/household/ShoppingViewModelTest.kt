/**
 * ShoppingViewModelTest — taps show at once and travel together; nothing is lost or doubled when they overlap with a slow server.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household

import com.billsplitter.app.core.app.AppInfo
import com.billsplitter.app.feature.groups.ItemSplitFlowTest
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository
import com.billsplitter.app.feature.groups.domain.usecase.ObserveActiveGroupIdUseCase
import com.billsplitter.app.feature.household.domain.HomeSession
import com.billsplitter.app.feature.household.domain.model.AddResult
import com.billsplitter.app.feature.household.domain.model.CatalogItem
import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.model.HomeOverview
import com.billsplitter.app.feature.household.domain.model.HomePrefs
import com.billsplitter.app.feature.household.domain.model.HomePerson
import com.billsplitter.app.feature.household.domain.model.Measure
import com.billsplitter.app.feature.household.domain.model.ShopDraft
import com.billsplitter.app.feature.household.domain.model.ShopItem
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.ShopSection
import com.billsplitter.app.feature.household.domain.model.ShopTrip
import com.billsplitter.app.feature.household.domain.model.ShoppingList
import com.billsplitter.app.feature.household.domain.model.Understood
import com.billsplitter.app.feature.household.domain.repository.HomeCatalogRepository
import com.billsplitter.app.feature.household.domain.repository.ShoppingRepository
import com.billsplitter.app.feature.household.domain.usecase.ParseShoppingTextUseCase
import com.billsplitter.app.feature.household.domain.usecase.SearchCatalogUseCase
import com.billsplitter.app.feature.household.domain.usecase.SuggestSwapsUseCase
import com.billsplitter.app.feature.household.domain.usecase.UnderstandItemsUseCase
import com.billsplitter.app.feature.household.domain.usecase.UsualItemsUseCase
import com.billsplitter.app.feature.settings.domain.model.AppSettings
import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository
import com.billsplitter.app.feature.settings.domain.usecase.AcceptAiConsentUseCase
import com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.billsplitter.app.feature.household.presentation.shopping.ShoppingIntent
import com.billsplitter.app.feature.household.presentation.shopping.ShoppingViewModel
import com.billsplitter.app.feature.update.domain.model.AppConfig
import com.billsplitter.app.feature.update.domain.repository.UpdateRepository
import com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingViewModelTest {
    private val milk = CatalogItem("milk", "لبن", "Milk", Measure.Litres, ShopPlace.Grocery, ShopSection.Dairy)
    private val eggs = CatalogItem("eggs", "بيض", "Eggs", Measure.Eggs, ShopPlace.Grocery, ShopSection.Dairy)

    /** A server that takes 200 ms for everything. */
    private class Server : ShoppingRepository {
        val lists = mutableMapOf("g" to mutableListOf<ShopItem>(), "h" to mutableListOf()); val calls = mutableListOf<String>(); var fail = false; var next = 1; var trip: ShopTrip? = null
        private val gone = mutableMapOf<String, ShopItem>()
        override val homes: StateFlow<List<HomeOverview>?> = MutableStateFlow(null)
        override fun forget() = Unit
        private suspend fun <T> call(name: String, block: () -> T): Result<T> { delay(200); calls += name; return if (fail) Result.failure(Exception("x")) else Result.success(block()) }
        private fun edit(id: String, f: (ShopItem) -> ShopItem) = lists.values.forEach { l -> l.replaceAll { if (it.id == id) f(it) else it } }
        override suspend fun setHome(groupId: String, on: Boolean) = call("home") {}
        override suspend fun prefs() = call("prefs") { HomePrefs() }
        override suspend fun setPrefs(prefs: HomePrefs) = call("set prefs") {}
        override suspend fun overview() = call("overview") { emptyList<HomeOverview>() }
        override suspend fun list(groupId: String): Result<ShoppingList> { delay(200); return Result.success(ShoppingList(true, true, lists.getValue(groupId).toList(), trips = listOfNotNull(trip), people = listOf(HomePerson("me", "A", null, true)))) }
        override suspend fun photos(groupId: String, keys: List<String>) = call("photos") { emptyMap<String, ByteArray>() }
        override suspend fun add(groupId: String, items: List<ShopDraft>) = call("add " + items.joinToString { "${it.item.key}=${it.quantity.amount}" }) {
            items.forEach { d -> val l = lists.getValue(groupId); val i = l.indexOfFirst { it.key == d.item.key && !it.got }
                if (i >= 0) l[i] = l[i].copy(quantity = d.quantity) else l += ShopItem("${next++}", d.item.key, d.item.nameAr, d.item.nameEn, d.item.place, d.quantity, addedBy = "me") }
            AddResult(items.size, false)
        }
        override suspend fun remove(itemId: String) = call("remove") { lists.values.forEach { l -> l.firstOrNull { it.id == itemId }?.let { gone[itemId] = it; l.remove(it) } } }
        override suspend fun restore(itemId: String) = call("restore") { lists.getValue("g") += gone.getValue(itemId); Unit }
        override suspend fun setGot(itemId: String, got: Boolean) = call("got $got") { edit(itemId) { it.copy(got = got, tripId = trip?.id) } }
        override suspend fun claim(itemId: String, on: Boolean) = call("claim") {}
        override suspend fun decline(itemId: String) = call("decline") {}
        override suspend fun swap(itemId: String, with: ShopDraft, ask: Boolean) = call("swap") {}
        override suspend fun answerSwap(itemId: String, yes: Boolean) = call("answer") {}
        override suspend fun saveOwn(groupId: String, name: String, place: ShopPlace, photo: ByteArray?, key: String?) = call("own") { "c:1" }
        override suspend fun learnWord(groupId: String, phrase: String, key: String) = call("learn $phrase=$key") {}
        override suspend fun understand(groupId: String, lines: List<String>) = call("ai ${lines.joinToString()}") { listOf(Understood(0, "milk", "لبن", ShopPlace.Grocery, "")) }
        override suspend fun startTrip(groupId: String, places: List<ShopPlace>, minutes: Int) = call("trip") { trip = ShopTrip("t", "me", true, places) }
        override suspend fun endTrip(tripId: String, cents: Long?, split: Boolean) = call("end") { trip = null }
        override suspend fun answerSuggestion(groupId: String, keys: List<String>, stillHave: Boolean) = call("due") {}
    }

    private class Groups : GroupsRepository by ItemSplitFlowTest.FakeGroups() { override val activeGroupId = MutableStateFlow<String?>("g") }

    private val settings = object : SettingsRepository { override val settings = MutableStateFlow(AppSettings()); override fun save(settings: AppSettings) { this.settings.value = settings } }
    private val server = Server(); private val groups = Groups()
    private fun viewModel(): ShoppingViewModel {
        val catalog = object : HomeCatalogRepository { override suspend fun catalog() = HomeCatalog(listOf(milk, eggs), emptyList()) }
        val config = object : UpdateRepository { override suspend fun config(platform: String) = Result.success<AppConfig?>(null); override val current = MutableStateFlow<AppConfig?>(null) }
        return ShoppingViewModel(server, catalog, ObserveActiveGroupIdUseCase(groups), HomeSession(), ObserveRemoteConfigUseCase(config, AppInfo()), ParseShoppingTextUseCase(), SearchCatalogUseCase(), SuggestSwapsUseCase(), UsualItemsUseCase(), UnderstandItemsUseCase(server), ObserveSettingsUseCase(settings), AcceptAiConsentUseCase(settings))
    }
    private fun TestScope.opened(): ShoppingViewModel = viewModel().also { it.onIntent(ShoppingIntent.Refresh); advanceUntilIdle() }
    private fun ShoppingViewModel.keys() = uiState.value.open.map { it.key }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test fun tapsShowAtOnceAndTravelTogether() = runTest {
        val vm = opened()
        vm.onIntent(ShoppingIntent.TileClicked("milk")); vm.onIntent(ShoppingIntent.AmountPicked("milk", 2.0)); vm.onIntent(ShoppingIntent.TileClicked("eggs"))
        assertEquals(listOf("milk", "eggs"), vm.keys()); assertTrue(server.calls.isEmpty())
        advanceUntilIdle()
        assertEquals(listOf("add milk=2.0, eggs=15.0"), server.calls); assertEquals(listOf("milk", "eggs"), vm.keys())
    }

    @Test fun removedBeforeItLeft() = runTest {
        val vm = opened()
        vm.onIntent(ShoppingIntent.TileClicked("milk")); vm.onIntent(ShoppingIntent.Removed("milk"))
        assertTrue(vm.keys().isEmpty()); advanceUntilIdle()
        assertTrue(server.calls.isEmpty()); assertTrue(server.lists.getValue("g").isEmpty())
    }

    @Test fun removedWhileItIsOnTheWay() = runTest {
        val vm = opened()
        vm.onIntent(ShoppingIntent.TileClicked("milk")); advanceTimeBy(1_000); runCurrent()  // the request left, no answer yet
        vm.onIntent(ShoppingIntent.Removed("milk")); advanceUntilIdle()
        assertEquals(listOf("add milk=1.0", "remove"), server.calls); assertTrue(vm.keys().isEmpty()); assertTrue(server.lists.getValue("g").isEmpty())
    }

    @Test fun changedWhileItIsOnTheWay() = runTest {
        val vm = opened()
        vm.onIntent(ShoppingIntent.TileClicked("milk")); advanceTimeBy(1_000); runCurrent()
        vm.onIntent(ShoppingIntent.AmountPicked("milk", 3.0)); assertEquals(3.0, vm.uiState.value.open.single().quantity.amount)
        advanceUntilIdle()
        assertEquals(listOf("add milk=1.0", "add milk=3.0"), server.calls); assertEquals(3.0, vm.uiState.value.open.single().quantity.amount)
    }

    @Test fun removeThenUndo() = runTest {
        val vm = opened(); vm.onIntent(ShoppingIntent.TileClicked("milk")); advanceUntilIdle()
        vm.onIntent(ShoppingIntent.Removed("milk")); assertTrue(vm.keys().isEmpty()); advanceTimeBy(600); runCurrent()
        vm.onIntent(ShoppingIntent.ToastClicked); advanceUntilIdle()
        assertEquals(listOf("milk"), vm.keys()); assertEquals("restore", server.calls.last())
    }

    @Test fun offlineTapComesBackOff() = runTest {
        val vm = opened(); server.fail = true
        vm.onIntent(ShoppingIntent.TileClicked("milk")); advanceTimeBy(1_500); runCurrent()
        assertTrue(vm.keys().isEmpty()); assertTrue(vm.uiState.value.toast != null)
    }

    @Test fun ticksOffWhileShopping() = runTest {
        val vm = opened(); vm.onIntent(ShoppingIntent.TileClicked("milk")); vm.onIntent(ShoppingIntent.TileClicked("eggs")); vm.onIntent(ShoppingIntent.QuickClosed); advanceUntilIdle()
        vm.onIntent(ShoppingIntent.GoShoppingClicked); vm.onIntent(ShoppingIntent.TripStarted); advanceUntilIdle()
        val id = vm.uiState.value.tripItems.first { it.key == "milk" }.id
        vm.onIntent(ShoppingIntent.GotToggled(id)); assertTrue(vm.uiState.value.tripItems.first { it.id == id }.got); advanceUntilIdle()
        assertEquals(2, vm.uiState.value.tripItems.size); assertEquals(1, vm.uiState.value.tripItems.count { it.got })
        vm.onIntent(ShoppingIntent.GotToggled(id)); vm.onIntent(ShoppingIntent.GotToggled(id)); advanceUntilIdle()  // two quick taps end where they started
        assertTrue(vm.uiState.value.tripItems.first { it.id == id }.got); assertTrue(server.lists.getValue("g").first { it.id == id }.got)
    }

    /** Asked only after consent, only about the unknown words, once; and what was added is taught. */
    @Test fun aiPlacesWhatThePhoneCannot() = runTest {
        val vm = opened(); vm.onIntent(ShoppingIntent.WriteClicked); vm.onIntent(ShoppingIntent.WriteChanged("بيض، حليبو"))
        vm.onIntent(ShoppingIntent.UnderstandClicked); advanceUntilIdle(); assertTrue(server.calls.isEmpty())
        vm.onIntent(ShoppingIntent.AiConsentAccepted); advanceUntilIdle()
        assertEquals(listOf("ai حليبو"), server.calls)
        vm.onIntent(ShoppingIntent.WriteChanged("بيض، حليبو، ")); vm.onIntent(ShoppingIntent.UnderstandClicked); advanceUntilIdle(); assertEquals(1, server.calls.size)
        vm.onIntent(ShoppingIntent.WriteAdded); advanceUntilIdle()
        assertEquals(setOf("eggs", "milk"), vm.keys().toSet()); assertEquals("learn حليبو=milk", server.calls.last())
    }

    @Test fun anotherGroupStartsClean() = runTest {
        val vm = opened(); vm.onIntent(ShoppingIntent.TileClicked("milk")); advanceUntilIdle()
        vm.onIntent(ShoppingIntent.Hidden); groups.activeGroupId.value = "h"; advanceUntilIdle()
        assertNull(vm.uiState.value.list)
        vm.onIntent(ShoppingIntent.Refresh); advanceUntilIdle()
        assertTrue(vm.keys().isEmpty()); assertFalse(vm.uiState.value.isLoading)
    }

    /** Leaving right after a tap must not lose it, or add it to the next group. */
    @Test fun leavingRightAfterATapStillSavesIt() = runTest {
        val vm = opened(); vm.onIntent(ShoppingIntent.TileClicked("milk"))
        vm.onIntent(ShoppingIntent.Hidden); groups.activeGroupId.value = "h"; advanceUntilIdle()
        assertEquals(listOf("milk"), server.lists.getValue("g").map { it.key }); assertTrue(server.lists.getValue("h").isEmpty())
    }
}
