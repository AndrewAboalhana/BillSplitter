/**
 * HouseholdParsers — get_shopping / get_home_bills / get_home_overview → domain. Pure, so the unit test can run them.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.data

import com.billsplitter.app.feature.household.domain.model.BillPayment
import com.billsplitter.app.feature.household.domain.model.daysBetween
import com.billsplitter.app.feature.household.domain.model.CatalogItem
import com.billsplitter.app.feature.household.domain.model.HomeBill
import com.billsplitter.app.feature.household.domain.model.HomeBills
import com.billsplitter.app.feature.household.domain.model.HomeMember
import com.billsplitter.app.feature.household.domain.model.HomeOverview
import com.billsplitter.app.feature.household.domain.model.HomePerson
import com.billsplitter.app.feature.household.domain.model.Measure
import com.billsplitter.app.feature.household.domain.model.BillPerson
import com.billsplitter.app.feature.household.domain.model.NextBill
import com.billsplitter.app.feature.household.domain.model.SwapOffer
import com.billsplitter.app.feature.household.domain.model.PaidBill
import com.billsplitter.app.feature.household.domain.model.QtyUnit
import com.billsplitter.app.feature.household.domain.model.Quantity
import com.billsplitter.app.feature.household.domain.model.ShopItem
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.ShopTrip
import com.billsplitter.app.feature.household.domain.model.ShoppingList
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal typealias AvatarUrl = (userId: String, version: Int) -> String?

private fun JsonObject.opt(k: String): String? = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull
private fun JsonObject.str(k: String): String = opt(k).orEmpty()
private fun JsonObject.cents(k: String): Long? = opt(k)?.toDoubleOrNull()?.toLong()
private fun JsonObject.int(k: String): Int = opt(k)?.toDoubleOrNull()?.toInt() ?: 0
private fun JsonObject.bool(k: String): Boolean = opt(k) == "true"
private fun JsonObject.rows(k: String): List<JsonObject> = (this[k] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
private fun JsonObject.strings(k: String): List<String> = (this[k] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }

internal fun parseShopping(o: JsonObject, avatar: AvatarUrl): ShoppingList = ShoppingList(
    isHome = o.bool("on"), writable = o.bool("writable"),
    items = o.rows("items").map { i ->
        ShopItem(
            i.str("id"), i.str("key"), i.str("ar"), i.str("en"), ShopPlace.of(i.str("place")), Quantity(i.str("qty").toDoubleOrNull() ?: 1.0, QtyUnit.of(i.str("unit"))),
            i.str("note"), i.bool("urgent"), i.bool("weekly"), i.opt("by"), i.opt("claimed"), i.bool("got"), i.opt("trip"),
            (i["ask"] as? JsonObject)?.let { SwapOffer(it.str("key"), it.str("ar"), it.str("en")) }, i.opt("ask_by"),
        )
    },
    own = o.rows("customs").map { c -> CatalogItem(c.str("key"), c.str("name"), c.str("name"), Measure.Pieces, ShopPlace.of(c.str("place")), section = null, photoVersion = c.int("photo_ver")) },
    trips = o.rows("trips").map { t -> ShopTrip(t.str("id"), t.str("user_id"), t.bool("me"), t.strings("places").map { ShopPlace.of(it) }) },
    usual = o.strings("usual"), due = o.strings("due"),
    words = (o["words"] as? JsonObject).orEmpty().mapNotNull { (w, k: JsonElement) -> (k as? JsonPrimitive)?.contentOrNull?.let { w to it } }.toMap(),
    people = o.rows("people").map { p -> HomePerson(p.str("user_id"), p.str("name"), p.int("avatar_ver").takeIf { it > 0 }?.let { avatar(p.str("user_id"), it) }, p.bool("me")) }, name = o.str("name"), currency = o.str("currency").ifBlank { "EGP" }, memberCount = o.int("members"),
)

internal fun parseHomeBills(o: JsonObject, avatar: AvatarUrl): HomeBills {
    val today = o.str("today")
    return HomeBills(
        isHome = o.bool("on"), writable = o.bool("writable"), currency = o.str("currency").ifBlank { "EGP" }, today = today,
        bills = o.rows("bills").map { b ->
            HomeBill(
                b.str("id"), b.str("kind"), b.str("name"), b.cents("cents"), b.str("due"), b.bool("monthly"), b.bool("shared"), b.bool("only_us"), b.bool("auto"), b.opt("by"), b.opt("claimed"),
                b.int("cycle"), b.cents("prev_cents"), b.bool("nudged"), b.strings("people"), b.rows("paid").map { BillPayment(it.str("member"), it.cents("cents") ?: 0L) }, daysBetween(today, b.str("due")),
            )
        },
        done = o.rows("done").map { PaidBill(it.str("kind"), it.str("name"), it.cents("cents") ?: 0L, it.strings("by")) },
        members = o.rows("members").map { m -> HomeMember(m.str("id"), m.opt("user_id"), m.str("name"), m.int("avatar_ver").takeIf { it > 0 }?.let { avatar(m.str("user_id"), it) }, m.bool("me")) },
    )
}

private fun JsonObject.person() = BillPerson(str("name"), bool("me"))

internal fun parseHomeOverview(a: JsonArray): List<HomeOverview> = a.mapNotNull { it as? JsonObject }.map { o ->
    val trip = o["trip"] as? JsonObject; val bill = o["bill"] as? JsonObject
    HomeOverview(
        o.str("group_id"), o.str("name"), o.str("currency").ifBlank { "EGP" }, o.int("count"), o.strings("items"), trip?.str("name"), trip?.bool("me") == true,
        bill?.let { NextBill(it.str("id"), it.str("kind"), it.str("name"), it.cents("cents"), daysBetween(it.str("today"), it.str("due")), it.int("cycle"), it.bool("mine"), it.bool("only_us"), it.bool("shared"), it.rows("people").map { p -> p.person() }, it.int("paid"), (it["claimed"] as? JsonObject)?.person()) },
        o.int("soon"),
    )
}
