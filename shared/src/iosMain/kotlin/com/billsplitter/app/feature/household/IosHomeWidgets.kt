/**
 * IosHomeWidgets — fills the App Group the widget extension reads: the content as JSON, tile colours, and each picture drawn once to a PNG.
 * Items ticked on a widget wait there too ([PENDING]); they go to the server before anything is read again.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.billsplitter.app.core.platform.toPngBytes
import com.billsplitter.app.feature.household.domain.HomeWidgets
import com.billsplitter.app.feature.household.domain.model.ArtShape
import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.model.HomeWidgetState
import com.billsplitter.app.feature.household.domain.repository.HomeCatalogRepository
import com.billsplitter.app.feature.household.domain.repository.ShoppingRepository
import com.billsplitter.app.feature.household.domain.usecase.HomeWidgetUseCase
import com.billsplitter.app.feature.household.presentation.drawArt
import com.billsplitter.app.feature.update.domain.model.Flags
import com.billsplitter.app.feature.update.domain.repository.UpdateRepository
import com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDefaults
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToFile
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskInvalid
import kotlin.coroutines.resume

interface IosBoolCallback { fun onResult(value: Boolean) }
interface IosDoneCallback { fun onDone() }

/** Implemented in Swift (WidgetBridge.swift): WidgetKit has no Kotlin API. */
interface IosWidgetHandler {
    fun reload()
    fun hasWidgets(callback: IosBoolCallback)
}
object IosWidgetBridge { var handler: IosWidgetHandler? = null }

@OptIn(ExperimentalForeignApi::class)
class IosHomeWidgets(private val group: String) : HomeWidgets, KoinComponent {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val lock = Mutex()
    private val defaults = NSUserDefaults(suiteName = group)
    private val json = Json { encodeDefaults = true }

    /** The app is leaving the screen: iOS gives it a few more seconds to finish. */
    override fun sync() {
        val app = UIApplication.sharedApplication; var task = UIBackgroundTaskInvalid
        fun end() { if (task != UIBackgroundTaskInvalid) { app.endBackgroundTask(task); task = UIBackgroundTaskInvalid } }
        task = app.beginBackgroundTaskWithExpirationHandler { end() }
        scope.launch { try { refresh() } finally { end() } }
    }

    suspend fun refresh() {
        withTimeoutOrNull(20_000) { runCatching { lock.withLock { sendPending(); if (hasWidgets()) load() } } }
    }

    private suspend fun hasWidgets(): Boolean = suspendCancellableCoroutine { c ->
        val h = IosWidgetBridge.handler
        if (h == null) c.resume(false) else h.hasWidgets(object : IosBoolCallback { override fun onResult(value: Boolean) { if (c.isActive) c.resume(value) } })
    }

    private suspend fun sendPending() {
        @Suppress("UNCHECKED_CAST") val ids = (defaults.stringArrayForKey(PENDING) as? List<String>).orEmpty(); if (ids.isEmpty()) return
        val shopping = get<ShoppingRepository>()
        // no answer from the network = keep it for next time; a refusal (already bought, removed) is an answer
        val left = ids.filter { id -> (shopping.setGot(id, true).exceptionOrNull() as? com.billsplitter.app.core.backend.BackendException)?.code == "network" }
        @Suppress("UNCHECKED_CAST") val now = (defaults.stringArrayForKey(PENDING) as? List<String>).orEmpty()
        defaults.setObject(now.filter { it in left || it !in ids }, forKey = PENDING)
    }

    private suspend fun load() {
        val remote = get<ObserveRemoteConfigUseCase>(); val widget = get<HomeWidgetUseCase>(); val catalog = get<HomeCatalogRepository>().catalog()
        if (remote().value == null) get<UpdateRepository>().config("ios")
        val on = remote.isOn(Flags.HOME_WIDGET)
        val state = if (remote().value == null) widget.cached() else widget.refresh(on && remote.isOn(Flags.HOME_SHOPPING), on && remote.isOn(Flags.HOME_BILLS))
        save(state, catalog)
        IosWidgetBridge.handler?.reload()
    }

    private fun save(s: HomeWidgetState, catalog: HomeCatalog) {
        val tints = HashMap<String, String>()
        picture("placeholder", catalog[PLACEHOLDER]?.art.orEmpty())
        (listOf("baladi-bread", "tomatoes", "milk") + s.items.map { it.key }).forEach { k -> catalog[k]?.let { tints[k] = it.tint; picture(k, it.art) } }
        s.bills.forEach { b -> catalog.bill(b.kind)?.let { tints["bill-${b.kind}"] = it.tint; picture("bill-${b.kind}", it.art) } }
        defaults.setObject(buildJsonObject { tints.forEach { (k, v) -> put(k, JsonPrimitive(v)) } }.toString(), forKey = "home_widget_tints")
        defaults.setObject(json.encodeToString(HomeWidgetState.serializer(), s), forKey = "home_widget_state")
    }

    private fun picture(key: String, art: List<ArtShape>) {
        if (art.isEmpty()) return
        val dir = (NSFileManager.defaultManager.containerURLForSecurityApplicationGroupIdentifier(group)?.path ?: return) + "/art"; val path = "$dir/${key.replace(":", "_")}.png"
        if (NSFileManager.defaultManager.fileExistsAtPath(path)) return
        NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
        val bmp = ImageBitmap(PX, PX)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bmp), Size(PX.toFloat(), PX.toFloat())) { drawArt(art) }
        val bytes = bmp.toPngBytes(); if (bytes.isEmpty()) return
        bytes.usePinned { NSData.dataWithBytes(it.addressOf(0), bytes.size.toULong()) }.writeToFile(path, true)
    }

    private companion object { const val PENDING = "home_widget_pending_got"; const val PLACEHOLDER = "crackers"; const val PX = 192 }
}
