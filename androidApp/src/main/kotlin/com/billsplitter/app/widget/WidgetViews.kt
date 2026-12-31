/**
 * WidgetViews — [HomeWidgetState] → RemoteViews, for the three widgets and their sizes. No network, no Koin: only draws what it is given.
 *
 * Direction follows the app's language, not the phone's, so it is set on every root.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.billsplitter.app.MainActivity
import com.billsplitter.app.android.R
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.model.HomeWidgetState

internal enum class WidgetKind { Shopping, Bills, Home }

internal class WidgetViews(private val context: Context, private val catalog: HomeCatalog, private val s: HomeWidgetState) {
    private val density = context.resources.displayMetrics.density
    private fun px(dp: Int) = (dp * density).toInt()

    fun build(kind: WidgetKind, widthDp: Int, heightDp: Int): RemoteViews = when {
        s.groupId == null || (kind == WidgetKind.Shopping && !s.shoppingOn) || (kind == WidgetKind.Bills && !s.billsOn) -> empty()
        kind == WidgetKind.Bills -> bills(heightDp)
        kind == WidgetKind.Home -> home(heightDp)
        widthDp < 230 -> small()
        else -> wide()
    }

    private fun views(layout: Int) = RemoteViews(context.packageName, layout).apply { setInt(R.id.w_root, "setLayoutDirection", if (s.rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR) }

    /* ───────── Layouts ───────── */

    private fun empty() = views(R.layout.widget_empty).apply {
        listOf("baladi-bread" to R.id.w_pic1, "tomatoes" to R.id.w_pic2, "milk" to R.id.w_pic3).forEach { (k, id) -> setImageViewBitmap(id, picture(k, 38, 38, tile = false)) }
        setTextViewText(R.id.w_title, tr("البيت محتاج إيه؟", "What does home need?")); setTextViewText(R.id.w_line, tr("دوس واختار جروب البيت", "Tap to choose your home group"))
        setOnClickPendingIntent(R.id.w_root, open(1))
    }

    private fun small() = views(R.layout.widget_shopping_small).apply {
        setTextViewText(R.id.w_count, "${s.count}"); setTextViewText(R.id.w_line, if (s.count == 0) tr("مفيش حاجة ناقصة", "Nothing missing") else tr("في الليستة", "on the list"))
        listOf(R.id.w_pic1, R.id.w_pic2, R.id.w_pic3).forEachIndexed { i, id -> val item = s.items.getOrNull(i); if (item == null) setViewVisibility(id, View.INVISIBLE) else { setViewVisibility(id, View.VISIBLE); setImageViewBitmap(id, picture(item.key, 40, 40, tile = false)); setContentDescription(id, item.name) } }
        setOnClickPendingIntent(R.id.w_root, open(2, SHOP, "list")); add()
    }

    private fun wide() = views(R.layout.widget_shopping).apply {
        setTextViewText(R.id.w_title, s.trip.ifEmpty { tr("هات معاك", "Shopping list") }); setTextViewText(R.id.w_line, s.listLine)
        tiles(); add(); setOnClickPendingIntent(R.id.w_root, open(2, SHOP, "list"))
    }

    private fun bills(heightDp: Int) = views(R.layout.widget_bills).apply {
        setTextViewText(R.id.w_title, tr("فواتير البيت", "Home bills")); setTextViewText(R.id.w_line, s.billsLine)
        rows(if (heightDp in 1..139) 1 else 2)
        setViewVisibility(R.id.w_done, if (s.bills.isEmpty()) View.VISIBLE else View.GONE); setTextViewText(R.id.w_done, tr("مفيش فواتير جاية", "No bills coming up"))
        setOnClickPendingIntent(R.id.w_root, open(3, BILLS)); setOnClickPendingIntent(R.id.w_add, open(3, BILLS)); setContentDescription(R.id.w_add, tr("ضيف فاتورة", "Add a bill"))
    }

    private fun home(heightDp: Int) = views(R.layout.widget_home).apply {
        setTextViewText(R.id.w_title, s.name); setTextViewText(R.id.w_line, (if (s.shoppingOn) s.listLine else s.billsLine).removePrefix("${s.name}، ").removePrefix("${s.name}, ").takeIf { it != s.name }.orEmpty())
        setViewVisibility(R.id.w_trip, if (s.trip.isEmpty()) View.GONE else View.VISIBLE); setTextViewText(R.id.w_trip_title, s.trip); setTextViewText(R.id.w_trip_hint, s.tripHint)
        setTextViewText(R.id.w_trip_add, tr("هات معاك…", "Bring…")); setOnClickPendingIntent(R.id.w_trip_add, open(4, SHOP, "write"))
        tiles(); if (!s.shoppingOn) { setViewVisibility(R.id.w_tiles, View.GONE); setViewVisibility(R.id.w_done, View.GONE) }
        rows(if (s.trip.isNotEmpty() && heightDp in 1..299) 1 else 2); setViewVisibility(R.id.w_hair, if (s.bills.isEmpty()) View.GONE else View.VISIBLE)
        add(); setOnClickPendingIntent(R.id.w_root, open(2, SHOP))
    }

    /* ───────── Parts ───────── */

    private fun RemoteViews.add() { setOnClickPendingIntent(R.id.w_add, open(4, SHOP, "write")); setContentDescription(R.id.w_add, tr("ضيف حاجة", "Add something")) }

    private fun RemoteViews.tiles() {
        val none = s.items.isEmpty()
        setViewVisibility(R.id.w_tiles, if (none) View.GONE else View.VISIBLE); setViewVisibility(R.id.w_done, if (none) View.VISIBLE else View.GONE); setTextViewText(R.id.w_done, tr("مفيش حاجة ناقصة ✓", "Nothing missing ✓"))
        TILES.forEachIndexed { i, (tile, pic, amount) ->
            val item = s.items.getOrNull(i)
            if (item == null) { setViewVisibility(tile, View.INVISIBLE); return@forEachIndexed }
            setViewVisibility(tile, View.VISIBLE); setImageViewBitmap(pic, picture(item.key, 74, 62, tile = true, tick = true)); setTextViewText(amount, item.amount)
            setContentDescription(tile, tr("${item.name}، ${item.amount}. دوس لما تجيبها", "${item.name}, ${item.amount}. Tap when you get it"))
            setOnClickPendingIntent(tile, PendingIntent.getBroadcast(context, 100 + i, Intent(context, WidgetActionReceiver::class.java).putExtra(WidgetActionReceiver.ITEM, item.id), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        }
    }

    private fun RemoteViews.rows(max: Int) = ROWS.forEachIndexed { i, r ->
        val b = s.bills.getOrNull(i)?.takeIf { i < max }
        if (b == null) { setViewVisibility(r.row, View.GONE); return@forEachIndexed }
        val kind = catalog.bill(b.kind)
        setViewVisibility(r.row, View.VISIBLE); setImageViewBitmap(r.pic, WidgetArt.draw(kind?.art.orEmpty(), kind?.tint ?: "#E2AE6C", px(40), px(40), density, tile = true, tick = false, rtl = s.rtl))
        setTextViewText(r.name, b.title + if (b.amount.isEmpty()) "" else tr("، ${b.amount}", ", ${b.amount}")); setTextViewText(r.whenText, "${b.whenText} · ${b.people}")
        setTextColor(r.whenText, context.getColorCompat(if (b.late) R.color.widget_red else if (b.soon) R.color.widget_ink else R.color.widget_sub))
        setViewVisibility(r.pay, if (b.mine) View.VISIBLE else View.GONE); setViewVisibility(r.remind, if (b.mine) View.GONE else View.VISIBLE)
        setTextViewText(r.pay, tr("دفعتها", "I paid")); setTextViewText(r.remind, tr("افتح", "Open"))
        setOnClickPendingIntent(r.pay, open(10 + i, BILLS, "pay", b.id)); setOnClickPendingIntent(r.row, open(3, BILLS)); setOnClickPendingIntent(r.remind, open(3, BILLS))
    }

    private fun picture(key: String, w: Int, h: Int, tile: Boolean, tick: Boolean = false) = (catalog[key] ?: catalog["crackers"]).let { WidgetArt.draw(it?.art.orEmpty(), it?.tint ?: "#E2AE6C", px(w), px(h), density, tile, tick, s.rtl) }

    /** Opens the app on the right tab; [start] = what to do there. */
    private fun open(request: Int, route: String? = null, start: String? = null, billId: String? = null): PendingIntent = PendingIntent.getActivity(
        context, 7_000 + request,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("group_id", s.groupId.takeIf { route != null }).putExtra("route", route).putExtra("home_start", start).putExtra("bill_id", billId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private class Row(val row: Int, val pic: Int, val name: Int, val whenText: Int, val pay: Int, val remind: Int)
    private companion object {
        const val SHOP = "home_shop"; const val BILLS = "home_bills"
        val TILES = listOf(Triple(R.id.w_tile1, R.id.w_pic1, R.id.w_amount1), Triple(R.id.w_tile2, R.id.w_pic2, R.id.w_amount2), Triple(R.id.w_tile3, R.id.w_pic3, R.id.w_amount3), Triple(R.id.w_tile4, R.id.w_pic4, R.id.w_amount4))
        val ROWS = listOf(Row(R.id.w_bill1, R.id.w_bill_pic1, R.id.w_bill_name1, R.id.w_bill_when1, R.id.w_bill_pay1, R.id.w_bill_remind1), Row(R.id.w_bill2, R.id.w_bill_pic2, R.id.w_bill_name2, R.id.w_bill_when2, R.id.w_bill_pay2, R.id.w_bill_remind2))
    }
}

private fun Context.getColorCompat(id: Int) = androidx.core.content.ContextCompat.getColor(this, id)
