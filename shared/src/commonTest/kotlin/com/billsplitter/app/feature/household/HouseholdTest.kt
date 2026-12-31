/**
 * HouseholdTest — amounts, reading a written list, search and swaps, bill shares, server payloads.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household

import com.billsplitter.app.feature.household.domain.model.HomeMember
import com.billsplitter.app.feature.household.domain.model.HomeBills
import com.billsplitter.app.feature.household.domain.model.HomeBill
import com.billsplitter.app.feature.household.domain.model.ShopItem
import com.billsplitter.app.feature.household.domain.model.ShoppingList
import com.billsplitter.app.feature.household.domain.model.HomeOverview
import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.feature.household.domain.model.daysBetween
import com.billsplitter.app.feature.household.data.parseHomeBills
import com.billsplitter.app.feature.household.data.parseHomeOverview
import com.billsplitter.app.feature.household.data.parseShopping
import com.billsplitter.app.feature.household.domain.model.CatalogItem
import com.billsplitter.app.feature.household.domain.model.Measure
import com.billsplitter.app.feature.household.domain.model.QtyUnit
import com.billsplitter.app.feature.household.domain.model.Quantity
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.ShopSection
import com.billsplitter.app.feature.household.domain.model.label
import com.billsplitter.app.feature.household.domain.model.step
import com.billsplitter.app.feature.household.domain.usecase.ParseShoppingTextUseCase
import com.billsplitter.app.feature.household.domain.usecase.SearchCatalogUseCase
import com.billsplitter.app.feature.household.domain.usecase.ShoppingWords
import com.billsplitter.app.feature.household.domain.usecase.SuggestSwapsUseCase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HouseholdTest {
    private fun item(key: String, ar: String, en: String, u: Measure, s: ShopSection = ShopSection.Pantry, vararg a: String) = CatalogItem(key, ar, en, u, ShopPlace.Grocery, s, a.toList())
    private val items = listOf(
        item("tomatoes", "طماطم", "Tomatoes", Measure.Weight, ShopSection.Vegetables), item("onions", "بصل", "Onions", Measure.Weight, ShopSection.Vegetables), item("potatoes", "بطاطس", "Potatoes", Measure.Weight, ShopSection.Vegetables),
        item("vine-leaves", "ورق عنب", "Vine leaves", Measure.Weight), item("rocket", "جرجير", "Rocket", Measure.Bunches),
        item("roumy", "جبنة رومي", "Roumy cheese", Measure.SmallWeight, ShopSection.Dairy, "رومي"), item("milk", "لبن", "Milk", Measure.Litres, ShopSection.Dairy), item("white-cheese", "جبنة بيضا", "White cheese", Measure.SmallWeight, ShopSection.Dairy),
        item("eggs", "بيض", "Eggs", Measure.Eggs, ShopSection.Dairy), item("cream", "قشطة", "Cream", Measure.Pieces, ShopSection.Dairy, "كريمة"),
        item("luncheon", "لانشون", "Luncheon", Measure.SmallWeight), item("mince", "لحمة مفرومة", "Minced meat", Measure.Weight), item("thighs", "وراك فراخ", "Chicken thighs", Measure.Weight), item("meds", "دوا", "Medicine", Measure.Pieces),
        item("coffee", "قهوة", "Coffee", Measure.SmallWeight, ShopSection.Hot, "بن"), item("bread", "عيش بلدي", "Baladi bread", Measure.Loaves, ShopSection.Bakery, "عيش", "bread"), item("oil", "زيت", "Oil", Measure.Litres), item("nuts", "لب وسوداني", "Seeds and nuts", Measure.SmallWeight), item("dish-soap", "صابون مواعين", "Dish soap", Measure.Pieces),
    )
    private val parse = ParseShoppingTextUseCase()
    private fun read(text: String, learned: Map<String, String> = emptyMap()) = parse(text, ShoppingWords(items, learned))
        .joinToString(" | ") { (it.key ?: "?${it.text}") + " " + it.quantity.label() + (if (it.note.isEmpty()) "" else " [${it.note}]") + if (it.urgent) " !" else "" }

    @AfterTest fun reset() { I18n.lang = AppLanguage.Ar }

    @Test fun amountsReadTheWayPeopleSayThem() {
        I18n.lang = AppLanguage.Ar
        fun kg(v: Double) = Quantity(v, QtyUnit.Kg).label()
        assertEquals(listOf("تُمن كيلو", "ربع كيلو", "نص كيلو", "تلات تربع كيلو", "كيلو", "كيلو ونص", "2 كيلو", "2 كيلو وربع", "1.4 كيلو"), listOf(.125, .25, .5, .75, 1.0, 1.5, 2.0, 2.25, 1.4).map(::kg))
        assertEquals("ربع", Quantity(.25, QtyUnit.Kg).label(short = true))
        assertEquals(listOf("كرتونة", "15 بيضة", "6 بيضات"), listOf(30.0, 15.0, 6.0).map { Quantity(it, QtyUnit.Egg).label() })
        assertEquals(listOf("كيس", "كيسين", "3 أكياس", "12 كيس"), listOf(1.0, 2.0, 3.0, 12.0).map { Quantity(it, QtyUnit.Pack).label() })
        assertEquals("بـ 20 ج.م", Quantity(20.0, QtyUnit.Money).label())
        I18n.lang = AppLanguage.En
        assertEquals(listOf("¼ kg", "1½ kg", "2 kg", "1½ L"), listOf(kg(.25), kg(1.5), kg(2.0), Quantity(1.5, QtyUnit.Litre).label()))
    }

    @Test fun stepsFollowTheItem() {
        fun walk(m: Measure, from: Double, up: Boolean, n: Int) = generateSequence(Quantity(from, m.unit)) { it.step(m, up) }.take(n).map { it.amount }.toList()
        assertEquals(listOf(.125, .25, .5, .75, 1.0), walk(Measure.SmallWeight, .125, true, 5))
        assertEquals(listOf(3.0, 5.0, 7.0), walk(Measure.Weight, 3.0, true, 3))
        assertEquals(listOf(7.0, 5.0, 3.0), walk(Measure.Weight, 7.0, false, 3))
        assertEquals(listOf(.125, .125), walk(Measure.SmallWeight, .125, false, 2))
        assertEquals(.5, Quantity(.6, QtyUnit.Kg).step(Measure.Weight, false).amount)
        for (m in Measure.entries) { assertTrue(m.default in m.stops, m.name); assertEquals(4, m.quick.size); for (u in m.units) assertTrue(m.startOf(u).amount in m.stopsFor(u), "${m.name} $u") }
    }

    @Test fun readsAList() {
        I18n.lang = AppLanguage.Ar
        assertEquals("roumy نص كيلو | luncheon ربع كيلو | eggs كرتونة | tomatoes بـ 20 ج.م", read("هات نص كيلو جبنة رومي وربع لانشون وكرتونة بيض وطماطم بعشرين جنيه"))
        assertEquals("tomatoes 2 كيلو | milk لتر | dish-soap واحدة", read("2 كيلو طماطم، لبن، صابون مواعين"))
        assertEquals("onions كيلو ونص | potatoes 2 كيلو | mince تلات تربع كيلو", read("كيلو ونص بصل و٢ كيلو بطاطس وتلات تربع كيلو لحمة مفرومة"))
        assertEquals("bread 10 أرغفة | vine-leaves كيلو | thighs كيلو", read("عايزين عيش وورق عنب ووراك فراخ"))  // "و" that belongs to the word stays
        assertEquals("meds واحدة [الضغط] !", read("دوا الضغط ضروري"))
        assertEquals("eggs 15 بيضة | oil 2 لتر | rocket حزمتين", read("بيض ١٥ وزيت لترين وحزمتين جرجير"))
        assertEquals("coffee ربع كيلو [محوّجة]", read("ربع قهوة محوّجة"))
        assertEquals("coffee ربع كيلو", read("250 جرام بن"))
        assertEquals("tomatoes 2 كيلو | milk لتر | bread 10 أرغفة", read("2kg tomatoes and milk, bread"))
        assertEquals("roumy نص كيلو | luncheon ربع كيلو | eggs كرتونة | tomatoes بـ 20 ج.م", read("Get half a kilo of Roumy cheese, a quarter of luncheon, a tray of eggs and 20 pounds of tomatoes"))
        assertEquals("milk لتر ونص | tomatoes كيلو [حمرا وناشفة]", read("لتر ونص لبن\n- الطماطم حمرا وناشفة"))
        assertEquals("tomatoes كيلو | onions نص كيلو | potatoes 2 كيلو", read("طماطم كيلو بصل نص كيلو بطاطس كيلوين"))  // no commas at all
        assertEquals("tomatoes 2 كيلو | onions نص كيلو", read("2 كيلو طماطم نص كيلو بصل"))
        assertEquals("nuts ربع كيلو | milk لتر", read("ربع لب وسوداني ولبن"))
        assertEquals("", read("  هات و ، , 2 كيلو "))
    }

    @Test fun doesNotGuess() {
        I18n.lang = AppLanguage.Ar
        assertEquals("?كريمة لوتس واحدة | milk لتر", read("كريمة لوتس ولبن"))  // shares a side name with cream
        assertEquals("cream واحدة", read("كريمة"))
        assertEquals("?فيب 2", read("2 فيب"))
        assertEquals("milk لتر", read("كريمة لوتس", mapOf("كريمة لوتس" to "milk")))  // a word this home taught the app
    }

    @Test fun searchAndSwaps() {
        assertEquals(listOf("roumy"), SearchCatalogUseCase()("رومى", items).map { it.key })
        assertEquals(listOf("roumy", "white-cheese"), SearchCatalogUseCase()("جبنه", items).map { it.key })
        assertTrue(SearchCatalogUseCase()(" ", items).isEmpty())
        val roumy = items.first { it.key == "roumy" }
        assertEquals("white-cheese", SuggestSwapsUseCase()(roumy, items, emptySet()).first().key)
        assertFalse("white-cheese" in SuggestSwapsUseCase()(roumy, items, setOf("white-cheese")).map { it.key })
    }

    @Test fun billsFromTheServer() {
        val b = parseHomeBills(Json.parseToJsonElement("""{"on":true,"writable":true,"currency":"EGP","today":"2026-12-31","members":[{"id":"a","user_id":"u","name":"Andrew","avatar_ver":3,"me":true},{"id":"k","user_id":null,"name":"Karim","avatar_ver":0,"me":false}],
          "bills":[{"id":"1","kind":"school","name":"x","cents":100001,"due":"2027-01-02","monthly":true,"shared":true,"only_us":false,"auto":true,"by":"u","claimed":null,"cycle":1,"prev_cents":null,"nudged":false,"people":["a","k"],"paid":[{"member":"k","cents":50000}]},
                   {"id":"2","kind":"elec","name":"y","cents":56000,"due":"2026-12-30","monthly":true,"shared":false,"only_us":false,"auto":true,"by":"u","claimed":"k","cycle":4,"prev_cents":54000,"nudged":true,"people":["a","k"],"paid":[]},
                   {"id":"3","kind":"net","name":"z","cents":null,"due":"2027-02-01","monthly":true,"shared":false,"only_us":true,"auto":true,"by":null,"claimed":null,"cycle":1,"prev_cents":null,"nudged":false,"people":null,"paid":[]}],
          "done":[{"kind":"gas","name":"g","cents":38000,"by":["k"]}]}""") as JsonObject) { u, v -> "$u?$v" }
        val (school, elec, net) = b.bills
        assertEquals(50001L to 50000L, school.owedBy("a") to school.owedBy("k"))
        assertTrue(school.isMine(b.me?.id)); assertEquals(listOf("a"), school.waiting); assertEquals(50001L, school.leftCents); assertEquals(2, school.daysLeft)
        assertFalse(elec.isMine("a"), "Karim took it"); assertTrue(elec.isMine("k")); assertEquals(-1, elec.daysLeft)
        assertNull(net.cents); assertNull(net.owedBy("a")); assertTrue(net.people.isEmpty())
        assertEquals(106001L to 88000L, b.leftCents to b.paidCents)
        assertEquals("u?3", b.me?.avatarUrl)
        assertEquals(1, daysBetween("2028-02-28", "2028-02-29")); assertEquals(365, daysBetween("2026-12-31", "2027-12-31"))
    }

    @Test fun listFromTheServer() {
        val l = parseShopping(Json.parseToJsonElement("""{"on":true,"writable":true,"items":[{"id":"1","key":"milk","ar":"لبن","en":"Milk","place":"grocery","qty":0.250,"unit":"kg","note":"","urgent":false,"weekly":true,"by":"u","claimed":null,"got":false,"trip":null},
          {"id":"2","key":"eggs","ar":"بيض","en":"Eggs","place":"grocery","qty":15,"unit":"egg","note":"n","urgent":true,"weekly":false,"by":null,"claimed":"u","got":true,"trip":"t"}],
          "customs":[{"key":"c:9","name":"لوتس","place":"attar","photo_ver":2}],"trips":[{"id":"t","user_id":"u","me":true,"places":["grocery","veg"]}],"usual":["milk"],"due":[],"words":{"لوتس":"c:9"},"people":[{"user_id":"u","name":"A","avatar_ver":0,"me":true}]}""") as JsonObject) { _, _ -> "x" }
        assertEquals(listOf("milk"), l.open.map { it.key }); assertEquals(.25, l.items[0].quantity.amount); assertNull(l.onList("eggs"))
        assertEquals(listOf(ShopPlace.Grocery, ShopPlace.Greengrocer), l.myTrip?.places); assertTrue(l.own.single().isOwn); assertEquals("c:9", l.words["لوتس"]); assertNull(l.people[0].avatarUrl)
        val o = parseHomeOverview(Json.parseToJsonElement("""[{"group_id":"g","name":"Home","currency":"EGP","count":2,"items":["milk"],"trip":null,"bill":{"id":"b","kind":"elec","name":"x","cents":5,"due":"2027-01-01","cycle":2,"today":"2026-12-31","only_us":false,"mine":true,"shared":true,"paid":1,"people":[{"name":"A","me":true},{"name":"K","me":false}],"claimed":null},"soon":3}]""") as JsonArray).single()
        assertEquals(3, o.billsSoon); assertEquals(listOf(true, false), o.bill?.people?.map { it.isMe }); assertEquals(1, o.bill?.paidCount); assertNull(o.bill?.claimedBy)
        assertEquals(1, o.bill?.daysLeft); assertNull(o.shopperName)
    }

    @Test fun widgetContent() = kotlinx.coroutines.test.runTest {
        I18n.lang = AppLanguage.En
        val home = HomeOverview("g", "Home", "EGP", 0, emptyList(), null, false, null)
        val list = ShoppingList(true, true, listOf(ShopItem("1", "milk", "لبن", "Milk", ShopPlace.Grocery, Quantity(1.0, QtyUnit.Litre)), ShopItem("2", "eggs", "بيض", "Eggs", ShopPlace.Grocery, Quantity(30.0, QtyUnit.Egg), urgent = true), ShopItem("3", "x", "x", "x", ShopPlace.Grocery, Quantity(1.0, QtyUnit.Piece), got = true)))
        val bill = HomeBill("b", "elec", "Electricity", 56000, "2027-01-01", true, false, false, true, null, null, 1, null, false, listOf("m"), emptyList(), 1)
        val bills = HomeBills(true, true, "EGP", "2026-12-31", listOf(bill), members = listOf(HomeMember("m", "u", "A", null, true)))
        val w = com.billsplitter.app.feature.household.domain.usecase.widgetState(home, list, bills, false) { _, n -> n }
        assertEquals(listOf("2", "1"), w.items.map { it.id }); assertEquals(2, w.count); assertEquals("1 tray", w.items[0].amount)  // urgent first, bought ones out
        assertTrue(w.bills.single().mine && w.bills.single().soon); assertEquals("560 EGP", w.bills.single().amount); assertEquals(false, w.rtl)
        val hidden = com.billsplitter.app.feature.household.domain.usecase.widgetState(home, null, bills, true) { _, n -> n }
        assertEquals("", hidden.bills.single().amount); assertTrue('5' !in hidden.billsLine); assertEquals(false, hidden.shoppingOn)
    }
}
