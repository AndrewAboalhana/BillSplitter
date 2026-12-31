/**
 * ShoppingViewModel — «هات معاك» of the open group.
 *
 * Tapping must feel instant, so changes to items show at once and travel a moment later in one request ([flush]); everything that writes goes through
 * one queue, so "add" always reaches the server before "remove" of the same item. After a write the list is read again: the server is the truth.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.shopping

import com.billsplitter.app.feature.household.domain.model.thingsLabel
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.toCentsOrZero
import com.billsplitter.app.feature.groups.domain.usecase.ObserveActiveGroupIdUseCase
import com.billsplitter.app.feature.household.domain.HomeSession
import com.billsplitter.app.feature.household.domain.HomeStart
import com.billsplitter.app.feature.household.domain.model.CatalogItem
import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.model.Measure
import com.billsplitter.app.feature.household.domain.model.ShopDraft
import com.billsplitter.app.feature.household.domain.model.ShopItem
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.ShoppingList
import com.billsplitter.app.feature.household.domain.model.step
import com.billsplitter.app.feature.household.domain.repository.HomeCatalogRepository
import com.billsplitter.app.feature.household.domain.repository.ShoppingRepository
import com.billsplitter.app.feature.household.domain.usecase.ParseShoppingTextUseCase
import com.billsplitter.app.feature.household.domain.usecase.ParsedItem
import com.billsplitter.app.feature.household.domain.usecase.SearchCatalogUseCase
import com.billsplitter.app.feature.household.domain.usecase.ShoppingWords
import com.billsplitter.app.feature.household.domain.usecase.SuggestSwapsUseCase
import com.billsplitter.app.feature.household.domain.usecase.UnderstandItemsUseCase
import com.billsplitter.app.feature.household.domain.usecase.UsualItemsUseCase
import com.billsplitter.app.feature.settings.domain.usecase.AcceptAiConsentUseCase
import com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.billsplitter.app.feature.household.presentation.Face
import com.billsplitter.app.feature.household.presentation.HomeToast
import com.billsplitter.app.feature.update.domain.model.Flags
import com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class ShoppingViewModel(
    private val repository: ShoppingRepository,
    private val catalogRepository: HomeCatalogRepository,
    private val activeGroup: ObserveActiveGroupIdUseCase,
    private val session: HomeSession,
    private val remoteConfig: ObserveRemoteConfigUseCase,
    private val parseText: ParseShoppingTextUseCase,
    private val search: SearchCatalogUseCase,
    private val suggestSwaps: SuggestSwapsUseCase,
    private val usualItems: UsualItemsUseCase,
    private val understand: UnderstandItemsUseCase,
    private val settings: ObserveSettingsUseCase,
    private val acceptAi: AcceptAiConsentUseCase,
) : BaseViewModel<ShoppingIntent, ShoppingUiState, ShoppingUiEffect>(ShoppingUiState()) {

    private var groupId: String? = null
    /** On screen now; this ViewModel outlives the screen and must not load every group that is opened. */
    private var shown = false
    /** Last answer of the server; [ShoppingUiState.list] = this + what is still travelling. */
    private var server: ShoppingList? = null
    private val pending = LinkedHashMap<String, ShopDraft>()
    private val removed = HashSet<String>()
    private val got = HashMap<String, Boolean>()
    private val queue = Mutex()
    private var flushJob: Job? = null
    private var toastJob: Job? = null
    private var undo: (() -> Unit)? = null
    private var toastId = 0
    private var words: ShoppingWords? = null
    private var wordsFor: Pair<List<CatalogItem>, Map<String, String>>? = null
    private val state get() = uiState.value

    init {
        viewModelScope.launch {
            val catalog = catalogRepository.catalog()
            setState { copy(catalog = catalog) }; render()
        }
        viewModelScope.launch { activeGroup().collect { id -> if (id != groupId) open(id) } }
    }

    private fun open(id: String?) {
        // a tap just before leaving still belongs to the group it was made in
        val old = groupId; val left = pending.values.toList()
        if (old != null && left.isNotEmpty()) viewModelScope.launch { queue.withLock { repository.add(old, left) } }
        groupId = id; server = null; pending.clear(); removed.clear(); got.clear(); flushJob?.cancel()
        setState { ShoppingUiState(catalog = catalog) }
        if (id != null && shown) load()
    }

    override fun onIntent(intent: ShoppingIntent) {
        when (intent) {
            ShoppingIntent.Hidden -> { shown = false; flushSoon(0) }
            ShoppingIntent.Refresh -> {
                shown = true
                setState { copy(urgentEnabled = remoteConfig.isOn(Flags.HOME_URGENT), suggestEnabled = remoteConfig.isOn(Flags.HOME_SUGGEST), voiceEnabled = remoteConfig.isOn(Flags.HOME_VOICE), aiEnabled = remoteConfig.isOn(Flags.HOME_AI)) }
                if (groupId != null) load()
                begin()
            }
            ShoppingIntent.BackClicked -> back()
            ShoppingIntent.TurnOnClicked -> write(busy = true) { repository.setHome(it, true) }
            ShoppingIntent.ToastClicked -> { val u = undo; closeToast(); u?.invoke() }

            is ShoppingIntent.QueryChanged -> { setState { copy(query = intent.text.take(80), quick = null) }; shelf() }
            is ShoppingIntent.SectionPicked -> { setState { copy(section = intent.section, query = "", quick = null) }; shelf() }
            is ShoppingIntent.TileClicked -> tile(intent.key)
            ShoppingIntent.SentenceAdded -> { val found = state.sentence; setState { copy(query = "") }; shelf(); addAll(found) }
            ShoppingIntent.QuickClosed -> { setState { copy(quick = null) }; flushSoon(0) }
            ShoppingIntent.ListClicked -> setState { copy(view = ShopView.List, quick = null) }
            is ShoppingIntent.DueAnswered -> answerDue(intent.stillHave)

            is ShoppingIntent.DetailsClicked -> setState { copy(sheet = ShopSheet.Details(intent.key), quick = null) }
            is ShoppingIntent.AmountPicked -> change(intent.key) { copy(quantity = quantity.copy(amount = intent.amount)) }
            is ShoppingIntent.Stepped -> change(intent.key) { copy(quantity = quantity.step(measureOf(item), intent.up)) }
            is ShoppingIntent.UnitPicked -> change(intent.key) { copy(quantity = measureOf(item).startOf(intent.unit)) }
            is ShoppingIntent.NoteChanged -> change(intent.key) { copy(note = intent.note.take(120)) }
            is ShoppingIntent.UrgentToggled -> toggleUrgent(intent.key)
            is ShoppingIntent.WeeklyToggled -> change(intent.key) { copy(weekly = weekly != true) }
            is ShoppingIntent.Removed -> remove(intent.key)
            is ShoppingIntent.ClaimToggled -> { val i = item(intent.itemId) ?: return; write { repository.claim(i.id, i.claimedBy == null) } }
            is ShoppingIntent.SwapAnswered -> write { repository.answerSwap(intent.itemId, intent.yes) }

            ShoppingIntent.SheetClosed -> { setState { copy(sheet = null) }; flushSoon(0) }
            ShoppingIntent.WriteClicked -> setState { copy(sheet = ShopSheet.Write(), quick = null) }
            is ShoppingIntent.WriteChanged -> written(intent.text)
            ShoppingIntent.ExampleClicked -> written(tr("هات نص كيلو جبنة رومي وربع لانشون وكرتونة بيض وطماطم بعشرين جنيه", "Half a kilo of Roumy cheese, a tray of eggs and 2 packs of pasta"))
            ShoppingIntent.UnderstandClicked -> if (settings().value.aiTextConsentGiven) askAi() else sheet<ShopSheet.Write> { copy(consent = true) }
            ShoppingIntent.AiConsentAccepted -> { acceptAi.forText(); sheet<ShopSheet.Write> { copy(consent = false) }; askAi() }
            ShoppingIntent.AiConsentDismissed -> sheet<ShopSheet.Write> { copy(consent = false) }
            ShoppingIntent.WriteAdded -> { val s = state.sheet as? ShopSheet.Write ?: return; setState { copy(sheet = null) }; addAll(s.found) }
            ShoppingIntent.NewItemClicked -> setState { copy(sheet = ShopSheet.NewItem(query.trim().take(40))) }
            is ShoppingIntent.NewItemNamed -> sheet<ShopSheet.NewItem> { copy(name = intent.name.take(40)) }
            is ShoppingIntent.NewItemPlaced -> sheet<ShopSheet.NewItem> { copy(place = intent.place) }
            ShoppingIntent.CameraClicked -> sendEffect(ShoppingUiEffect.Ui.TakePhoto)
            ShoppingIntent.GalleryClicked -> sendEffect(ShoppingUiEffect.Ui.PickPhoto)
            ShoppingIntent.MicClicked -> sendEffect(ShoppingUiEffect.Ui.Listen)
            is ShoppingIntent.Heard -> written(listOf((state.sheet as? ShopSheet.Write)?.text.orEmpty().trim(), intent.text.trim()).filter { it.isNotEmpty() }.joinToString("\n"))
            is ShoppingIntent.PhotoPicked -> sheet<ShopSheet.NewItem> { copy(photo = intent.jpeg) }
            ShoppingIntent.NewItemSaved -> saveNewItem()

            ShoppingIntent.GoShoppingClicked -> if (state.list?.myTrip != null) setState { copy(view = ShopView.Trip) } else setState { copy(sheet = ShopSheet.Where(open.map { it.place }.toSet())) }
            is ShoppingIntent.PlaceToggled -> sheet<ShopSheet.Where> { copy(places = if (intent.place in places) places - intent.place else places + intent.place) }
            ShoppingIntent.TripStarted -> startTrip()
            ShoppingIntent.TripOpened -> setState { copy(view = ShopView.Trip, quick = null) }
            is ShoppingIntent.GotToggled -> toggleGot(intent.itemId)
            is ShoppingIntent.MissingClicked -> missing(intent.itemId)
            is ShoppingIntent.SwapPicked -> sheet<ShopSheet.Missing> { copy(picked = if (picked == intent.key) null else intent.key) }
            ShoppingIntent.SwapAsked -> swap(ask = true)
            ShoppingIntent.SwapTaken -> swap(ask = false)
            ShoppingIntent.DoneClicked -> setState { copy(sheet = ShopSheet.Cost()) }
            is ShoppingIntent.CostChanged -> sheet<ShopSheet.Cost> { copy(amount = intent.text) }
            is ShoppingIntent.TripEnded -> endTrip(intent.split)
        }
    }

    private inline fun <reified T : ShopSheet> sheet(crossinline change: T.() -> T) = setState { (sheet as? T)?.let { copy(sheet = it.change()) } ?: this }

    private fun back() {
        when {
            state.quick != null -> onIntent(ShoppingIntent.QuickClosed)
            state.view != ShopView.Grid -> setState { copy(view = ShopView.Grid) }
            state.query.isNotEmpty() || state.section != null -> onIntent(ShoppingIntent.SectionPicked(null))
            else -> { flushSoon(0); sendEffect(ShoppingUiEffect.Navigation.NavigateBack) }
        }
    }

    /** Opened from the Home card or a notification. */
    private fun begin() {
        when (session.start.value) {
            HomeStart.Write -> setState { copy(sheet = ShopSheet.Write()) }
            HomeStart.List -> setState { copy(view = ShopView.List) }
            is HomeStart.Pay, null -> return
        }
        session.start.value = null
    }

    /* ───────── Server ───────── */

    private fun load() { viewModelScope.launch { queue.withLock { reload() } } }

    private suspend fun reload() {
        val id = groupId ?: return
        repository.list(id).onSuccess { l ->
            if (id != groupId) return
            server = l; removed.retainAll(l.items.map { it.id }.toSet())
            setState { copy(isLoading = false, errorMessage = null) }; render(); loadPhotos(id, l)
        }.onFailure { e -> if (id == groupId) setState { copy(isLoading = false, errorMessage = if (list == null) e.toUserMessage() else null) } }
    }

    private suspend fun loadPhotos(id: String, l: ShoppingList) {
        val missing = l.own.filter { it.photoVersion > 0 && it.key !in state.photos }.map { it.key }.take(40)
        if (missing.isNotEmpty()) repository.photos(id, missing).onSuccess { p -> if (id == groupId) setState { copy(photos = photos + p) } }
    }

    /** One write at a time, after whatever was tapped before it; then the fresh list. */
    private fun write(busy: Boolean = false, onDone: () -> Unit = {}, block: suspend (groupId: String) -> Result<*>) {
        val id = groupId ?: return
        if (busy) { if (state.isBusy) return; setState { copy(isBusy = true) } }
        viewModelScope.launch {
            queue.withLock {
                flush()
                block(id).onSuccess { onDone() }.onFailure { toast(it.toUserMessage()) }
                reload()
            }
            if (busy) setState { copy(isBusy = false) }
        }
    }

    private fun flushSoon(ms: Long) {
        if (pending.isEmpty()) return
        flushJob?.cancel()
        // only the wait is cancelled by a newer tap, never a request that already left
        flushJob = viewModelScope.launch { delay(ms); viewModelScope.launch { queue.withLock { if (flush()) reload() } } }
    }

    /** Sends every changed item in one request. Runs inside [queue]. */
    private suspend fun flush(): Boolean {
        val id = groupId ?: return false
        val batch = pending.toMap(); if (batch.isEmpty()) return false
        repository.add(id, batch.values.toList())
            .onSuccess { if (it.urgentCapped) toast(tr("وصلت لحد «ضروري» النهارده، اتضافت عادي", "You reached today's urgent limit, so it was added as normal")) }
            .onFailure { toast(it.toUserMessage()) }
        // a newer tap on the same item waits for the next request
        batch.forEach { (k, v) -> if (pending[k] === v) pending.remove(k) }
        return true
    }

    /* ───────── What is on screen ───────── */

    private fun render() {
        val s = server; val catalog = state.catalog
        if (s != null) {
            val items = s.items.filter { it.id !in removed }.map { i ->
                val d = pending[i.key].takeIf { !i.got }
                (if (d == null) i else i.copy(quantity = d.quantity, note = d.note ?: i.note, urgent = d.urgent ?: i.urgent, weekly = d.weekly ?: i.weekly)).let { it.copy(got = got[it.id] ?: it.got, tripId = if (got[it.id] == true) s.myTrip?.id else it.tripId) }
            }
            val known = items.filter { !it.got }.map { it.key }.toSet()
            val fresh = pending.values.filter { it.item.key !in known }.map { d ->
                ShopItem(NEW + d.item.key, d.item.key, d.item.nameAr, d.item.nameEn, d.item.place, d.quantity, d.note.orEmpty(), d.urgent == true, d.weekly == true, addedBy = s.me)
            }
            setState { copy(list = s.copy(items = items + fresh)) }
            val inputs = catalog?.let { (it.items + s.own) to s.words }
            if (inputs != null && inputs != wordsFor) { wordsFor = inputs; words = ShoppingWords(inputs.first, inputs.second) }
        }
        shelf()
    }

    private fun shelf() {
        val c = state.catalog ?: return; val l = state.list ?: return
        val q = state.query
        if (q.isBlank()) { setState { copy(shelf = section?.let { s -> c.items.filter { it.section == s } } ?: usualItems(c, l), sentence = emptyList()) }; return }
        val found = words?.let { parseText(q, it) }.orEmpty()
        // "نص كيلو جبنة" or two things at once: offer to add it as said; a plain name only searches
        val sentence = if (found.size > 1 && found.any { it.key != null } || found.firstOrNull()?.let { p -> p.key != null && item(p.key, c)?.let { p.quantity != it.measure.defaultQuantity || p.note.isNotEmpty() } == true } == true) found else emptyList()
        setState { copy(shelf = search(q, l.own + c.items), sentence = sentence) }
    }

    private fun item(key: String, catalog: HomeCatalog): CatalogItem? = catalog[key] ?: server?.own?.firstOrNull { it.key == key }
    private fun item(id: String): ShopItem? = state.list?.items?.firstOrNull { it.id == id }
    private fun measureOf(i: CatalogItem): Measure = i.measure

    /* ───────── Items ───────── */

    private fun tile(key: String) {
        if (!state.writable) return
        val i = state.item(key) ?: return
        if (state.list?.onList(key) == null) { pending[key] = ShopDraft(i, i.measure.defaultQuantity); render() }
        setState { copy(quick = key) }
        flushSoon(WAIT)
    }

    private fun change(key: String, how: ShopDraft.() -> ShopDraft) {
        val on = state.list?.onList(key) ?: return; val i = state.item(key) ?: CatalogItem(on.key, on.nameAr, on.nameEn, Measure.entries.firstOrNull { it.unit == on.quantity.unit } ?: Measure.Pieces, on.place, null)
        pending[key] = ShopDraft(i, on.quantity, on.note, on.urgent, on.weekly).how()
        render(); flushSoon(WAIT)
    }

    /** Urgent rings phones, so it waits longer: a wrong tap can still be taken back (closing the sheet sends it). */
    private fun toggleUrgent(key: String) { change(key) { copy(urgent = urgent != true) }; flushSoon(URGENT_WAIT) }

    private fun remove(key: String) {
        val on = state.list?.onList(key) ?: return; val draft = pending.remove(key)
        setState { copy(quick = null, sheet = if (sheet is ShopSheet.Details) null else sheet) }
        if (on.id.startsWith(NEW)) {
            render()
            // it may already be on its way: look it up once the queue is free
            write { val id = server?.onList(key)?.id; if (id != null && key !in pending) repository.remove(id) else Result.success(Unit) }
        } else { removed += on.id; render(); write { repository.remove(on.id).onFailure { removed -= on.id } } }
        val again = draft ?: state.item(key)?.let { ShopDraft(it, on.quantity, on.note, on.urgent, on.weekly) }
        toast(tr("شلنا ${on.name}", "${on.name} removed"), action = tr("رجّعها", "Undo")) {
            if (on.id.startsWith(NEW)) { if (again != null) { pending[key] = again; render(); flushSoon(0) } } else { removed -= on.id; write { repository.restore(on.id) } }
        }
    }

    private fun addAll(found: List<ParsedItem>) {
        if (found.isEmpty()) return
        write(busy = true, onDone = { toast(tr("ضفنا ${thingsLabel(found.size)}", "${thingsLabel(found.size)} added")) }) { id ->
            val taught = LinkedHashMap<String, String>()
            val drafts = found.mapNotNull { p ->
                val known = p.key?.let { state.item(it) } ?: (p.place ?: ShopPlace.Grocery).let { place -> repository.saveOwn(id, p.text.take(40), place, null, null).getOrElse { return@write Result.failure<Unit>(it) }.let { k -> CatalogItem(k, p.text.take(40), p.text.take(40), Measure.Pieces, place, null) } }
                // what the AI placed and the person then added: next time the phone knows it, for free
                p.heard?.takeIf { it.isNotBlank() && it != known.nameAr }?.let { taught[it] = known.key }
                ShopDraft(known, p.quantity, p.note.ifEmpty { null }, true.takeIf { p.urgent }, null)
            }.associateBy { it.item.key }.values.toList()
            repository.add(id, drafts).onSuccess { taught.forEach { (words, key) -> repository.learnWord(id, words, key) } }
        }
    }

    private fun written(text: String) {
        val t = text.take(600)
        val found = understand.merge(words?.let { parseText(t, it) }.orEmpty().take(40)) { state.item(it) }
        sheet<ShopSheet.Write> { copy(text = t, found = found, unknown = understand.unknown(found).size) }
    }

    private fun askAi() {
        val s = state.sheet as? ShopSheet.Write ?: return; val id = groupId ?: return; if (s.asking || s.unknown == 0) return
        sheet<ShopSheet.Write> { copy(asking = true) }
        viewModelScope.launch {
            understand(id, s.found).onFailure { toast(it.toUserMessage()) }
            sheet<ShopSheet.Write> { copy(asking = false) }
            (state.sheet as? ShopSheet.Write)?.let { written(it.text) } // they may have typed on meanwhile
        }
    }

    private fun saveNewItem() {
        val s = state.sheet as? ShopSheet.NewItem ?: return; val name = s.name.trim(); if (name.isEmpty()) return
        write(busy = true, onDone = { setState { copy(sheet = null, query = "") }; toast(tr("$name اتضافت لليستة", "$name is on the list")) }) { id ->
            val key = repository.saveOwn(id, name, s.place, s.photo, null).getOrElse { return@write Result.failure<Unit>(it) }
            if (s.photo != null) setState { copy(photos = photos + (key to s.photo)) }
            repository.add(id, listOf(ShopDraft(CatalogItem(key, name, name, Measure.Pieces, s.place, null), Measure.Pieces.defaultQuantity)))
        }
    }

    private fun answerDue(stillHave: Boolean) {
        val due = state.due; if (due.isEmpty()) return
        setState { copy(dueHidden = true) }
        write { id ->
            if (!stillHave) repository.add(id, due.map { ShopDraft(it, it.measure.defaultQuantity) }).onFailure { return@write Result.failure<Unit>(it) }
            repository.answerSuggestion(id, due.map { it.key }, stillHave)
        }
    }

    /* ───────── Trip ───────── */

    private fun startTrip() {
        val places = (state.sheet as? ShopSheet.Where)?.places?.toList().orEmpty(); if (places.isEmpty()) return
        write(busy = true, onDone = { setState { copy(sheet = null, view = ShopView.Trip) }; toast(tr("بلّغنا البيت إنك نازل", "Home knows you're going"), tr("لو حد ضاف حاجة هتظهرلك هنا", "Anything they add shows up here")) }) { repository.startTrip(it, places, MINUTES) }
    }

    private fun toggleGot(id: String) {
        val i = item(id) ?: return; val on = !i.got
        got[id] = on; render()
        viewModelScope.launch { queue.withLock { flush(); repository.setGot(id, on).onFailure { got.remove(id); toast(it.toUserMessage()) }.onSuccess { server = server?.let { s -> s.copy(items = s.items.map { x -> if (x.id == id) x.copy(got = on, tripId = s.myTrip?.id) else x }) } }; if (got[id] == on) got.remove(id); render() } }
    }

    private fun missing(id: String) {
        val i = item(id) ?: return; val c = state.catalog ?: return; val l = state.list ?: return
        val swaps = c[i.key]?.let { suggestSwaps(it, c.items, l.open.map { o -> o.key }.toSet()) }.orEmpty()
        setState { copy(sheet = ShopSheet.Missing(id, swaps, swaps.firstOrNull()?.key)) }
    }

    private fun swap(ask: Boolean) {
        val s = state.sheet as? ShopSheet.Missing ?: return; val i = item(s.itemId) ?: return; val with = s.swaps.firstOrNull { it.key == s.picked } ?: return
        // same unit → same amount; a different kind of item starts from its own usual amount
        val draft = ShopDraft(with, if (i.quantity.unit in with.measure.units) i.quantity else with.measure.defaultQuantity)
        val asked = state.list?.person(i.addedBy)
        write(busy = true, onDone = {
            setState { copy(sheet = null) }
            if (ask) toast(tr("سألنا ${asked?.name ?: "البيت"}", "Asked ${asked?.name ?: "home"}"), tr("الرد هيوصلك هنا", "The answer will show up here"), asked?.face()) else toast(tr("بدّلناها بـ ${with.name}", "Swapped for ${with.name}"))
        }) { repository.swap(i.id, draft, ask) }
    }

    private fun endTrip(split: Boolean) {
        val s = state.sheet as? ShopSheet.Cost ?: return; val trip = state.list?.myTrip ?: return; val cents = s.amount.toCentsOrZero().takeIf { it > 0 }
        if (split && cents == null) return
        write(busy = true, onDone = {
            setState { copy(sheet = null, view = ShopView.Grid) }
            toast(if (split) tr("اتسجّلت واتقسمت على البيت", "Saved and split with home") else tr("تسلم إيدك", "Thank you"), if (split) tr("هتلاقيها في المصروفات", "You'll find it in Expenses") else null)
        }) { repository.endTrip(trip.id, cents, split) }
    }

    /* ───────── Messages ───────── */

    private fun toast(text: String, caption: String? = null, face: Face? = null, action: String? = null, onAction: (() -> Unit)? = null) {
        toastJob?.cancel(); undo = onAction; toastId++
        setState { copy(toast = HomeToast(toastId, text, caption, face, action)) }
        toastJob = viewModelScope.launch { delay(TOAST); closeToast() }
    }
    private fun closeToast() { undo = null; setState { copy(toast = null) } }

    private companion object { const val NEW = "new:"; const val WAIT = 900L; const val URGENT_WAIT = 4_000L; const val TOAST = 4_500L; const val MINUTES = 10 }
}
