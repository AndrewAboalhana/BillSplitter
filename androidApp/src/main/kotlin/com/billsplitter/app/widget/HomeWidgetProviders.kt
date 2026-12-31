/**
 * HomeWidgetProviders — the three receivers Android talks to, the ✓ press, and [AndroidHomeWidgets] which redraws them all.
 *
 * Refreshes happen when: the app goes to the background, a «بيتنا» push arrives, something is pressed on a widget, and every two hours. Never without a widget on screen.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import com.billsplitter.app.feature.household.domain.HomeWidgets
import com.billsplitter.app.feature.household.domain.model.HomeWidgetState
import com.billsplitter.app.feature.household.domain.repository.HomeCatalogRepository
import com.billsplitter.app.feature.household.domain.usecase.HomeWidgetUseCase
import com.billsplitter.app.feature.update.domain.model.Flags
import com.billsplitter.app.feature.update.domain.repository.UpdateRepository
import com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

sealed class HomeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = work { AndroidHomeWidgets.redraw(context, load = true) }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = work { AndroidHomeWidgets.redraw(context, load = false) }
}
class ShoppingWidget : HomeWidgetProvider()
class BillsWidget : HomeWidgetProvider()
class HomeWidget : HomeWidgetProvider()

/** ✓ on an item: leaves the widget at once, and comes back if the server didn't get it. */
class WidgetActionReceiver : BroadcastReceiver(), KoinComponent {
    override fun onReceive(context: Context, intent: Intent) {
        val item = intent.getStringExtra(ITEM) ?: return
        work {
            val widget = get<HomeWidgetUseCase>()
            kotlinx.coroutines.coroutineScope { val sent = launch { widget.got(item) }; launch { kotlinx.coroutines.yield(); AndroidHomeWidgets.redraw(context, load = false) }; sent.join() }
            AndroidHomeWidgets.redraw(context, load = true)
        }
    }
    companion object { const val ITEM = "item_id" }
}

/** Android gives a receiver about ten seconds. */
private fun BroadcastReceiver.work(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.Default).launch { try { withTimeoutOrNull(9_000) { runCatching { block() } } } finally { pending.finish() } }
}

class AndroidHomeWidgets(private val context: Context) : HomeWidgets, KoinComponent {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun sync() {
        scope.launch {
            runCatching {
                val remote = get<ObserveRemoteConfigUseCase>()
                if (remote().value == null) return@runCatching  // not loaded: leave the widgets as they are
                val shop = remote.isOn(Flags.HOME_SHOPPING); val bills = remote.isOn(Flags.HOME_BILLS); val on = remote.isOn(Flags.HOME_WIDGET)
                offer(ShoppingWidget::class.java, on && shop); offer(BillsWidget::class.java, on && bills); offer(HomeWidget::class.java, on && shop && bills)
                redraw(context, load = true)
            }
        }
    }

    /** A closed feature isn't in the phone's widget picker at all. */
    private fun offer(c: Class<*>, on: Boolean) {
        val name = ComponentName(context, c); val want = if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED; val now = context.packageManager.getComponentEnabledSetting(name)
        if (now == want || (!on && now == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)) return
        context.packageManager.setComponentEnabledSetting(name, want, PackageManager.DONT_KILL_APP)
    }

    companion object : KoinComponent {
        private val KINDS = listOf(ShoppingWidget::class.java to WidgetKind.Shopping, BillsWidget::class.java to WidgetKind.Bills, HomeWidget::class.java to WidgetKind.Home)
        private val lock = Mutex()

        suspend fun redraw(context: Context, load: Boolean) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = KINDS.flatMap { (c, k) -> manager.getAppWidgetIds(ComponentName(context, c)).map { it to k } }
            if (ids.isEmpty()) return
            val widget = get<HomeWidgetUseCase>()
            val state = if (load) lock.withLock { fresh(widget) } else widget.cached()
            val views = WidgetViews(context, get<HomeCatalogRepository>().catalog(), state)
            ids.forEach { (id, kind) ->
                val o = manager.getAppWidgetOptions(id)
                manager.updateAppWidget(id, views.build(kind, o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).let { if (it == 0) 250 else it }, o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)))
            }
        }

        private suspend fun fresh(widget: HomeWidgetUseCase): HomeWidgetState {
            val remote = get<ObserveRemoteConfigUseCase>()
            // started by the system, no screen opened yet: the switches aren't loaded
            if (remote().value == null) get<UpdateRepository>().config("android")
            if (remote().value == null) return widget.cached()
            return widget.refresh(remote.isOn(Flags.HOME_SHOPPING), remote.isOn(Flags.HOME_BILLS))
        }
    }
}
