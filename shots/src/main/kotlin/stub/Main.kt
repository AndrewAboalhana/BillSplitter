package stub
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.core.ui.*
import com.billsplitter.app.feature.household.data.parseHomeCatalog
import com.billsplitter.app.feature.household.domain.model.*
import com.billsplitter.app.feature.household.domain.usecase.*
import com.billsplitter.app.feature.household.presentation.*
import com.billsplitter.app.feature.household.presentation.bills.*
import com.billsplitter.app.feature.household.presentation.shopping.*
import com.billsplitter.app.feature.household.presentation.settings.*
import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import java.io.File
fun shot(n: String, w: Int = 562, h: Int = 1218, c: @Composable () -> Unit) = try {
    val s = ImageComposeScene(w, h, Density(1.44f)) { AppTheme { c() } }
    var t = 0L; repeat(60) { s.render(t); t += 16_000_000 }
    File("out/$n.png").writeBytes(s.render(t).encodeToData()!!.bytes); s.close()
} catch (e: Throwable) { println("FAIL $n"); e.printStackTrace() }
@Composable internal fun Over(back: @Composable () -> Unit, sheet: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) { back(); Box(Modifier.fillMaxSize().background(Color(0x80050C09)))
        Column(Modifier.align(Alignment.BottomCenter).padding(top = 40.dp).clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)).background(AppColors.Bg)) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 14.dp).size(42.dp, 4.dp).background(AppColors.Track)); SheetBody(sheet) } }
}
fun main(args: Array<String>) {
    File("out").mkdirs(); val cat = parseHomeCatalog(File("../shared/src/commonMain/composeResources/files/home_catalog.json").readText())
    for (lang in AppLanguage.entries) for (dark in listOf(false, true)) {
        I18n.lang = lang; AppColors.isDark = dark; val ar = lang == AppLanguage.Ar; val k = "${if (ar) "ar" else "en"}-${if (dark) "dark" else "light"}"
        fun n(a: String, e: String) = if (ar) a else e
        val ppl = listOf(HomePerson("me", n("أندرو", "Andrew"), "x", true), HomePerson("mm", n("ماما", "Mum"), "x", false), HomePerson("k", n("كريم", "Karim"), null, false), HomePerson("s", n("سارة", "Sara"), "x", false))
        fun it(id: String, key: String, q: Quantity, by: String, note: String = "", urg: Boolean = false, got: Boolean = false, cl: String? = null, ask: SwapOffer? = null) = cat[key]!!.let { c -> ShopItem(id, key, c.nameAr, c.nameEn, c.place, q, note, urg, false, by, cl, got, null, ask, if (ask != null) "k" else null) }
        val few = listOf(it("1", "baladi-bread", Quantity(10.0, QtyUnit.Loaf), "mm"), it("2", "tomatoes", Quantity(1.5, QtyUnit.Kg), "mm", n("ناشفة", "firm")), it("3", "eggs", Quantity(15.0, QtyUnit.Egg), "s"))
        val med = cat.items.first { it.section == ShopSection.Pharmacy }.key
        val many = few + listOf(it("4", "roumy-cheese", Quantity(.5, QtyUnit.Kg), "me", ask = SwapOffer("cheddar", "شيدر", "Cheddar")), it("5", "luncheon", Quantity(.25, QtyUnit.Kg), "mm"), it("6", med, Quantity(1.0, QtyUnit.Piece), "mm", urg = true))
        val L = ShoppingList(true, true, few, people = ppl, name = n("بيتنا", "Our home"), memberCount = 4)
        val tabs = HomeTabsInfo(true, true, 3, 1)
        val usual = UsualItemsUseCase()(cat, L)
        val g = ShoppingUiState(isLoading = false, catalog = cat, list = L, shelf = usual, urgentEnabled = true, suggestEnabled = true, voiceEnabled = true)
        val gm = g.copy(list = L.copy(items = many))
        val words = ShoppingWords(cat.items); val parse = ParseShoppingTextUseCase()
        @Composable fun S(s: ShoppingUiState) = ShoppingContent(s, tabs, {}) {}
        shot("$k-s01") { S(g) }
        shot("$k-s02") { S(g.copy(list = L.copy(items = few + it("9", "roumy-cheese", Quantity(.25, QtyUnit.Kg), "me")), quick = "roumy-cheese")) }
        shot("$k-s03") { Over({ S(gm) }) { ShoppingSheetContent(gm.copy(sheet = ShopSheet.Details("roumy-cheese"))) {} } }
        shot("$k-s04") { S(g.copy(section = ShopSection.Dairy, shelf = cat.items.filter { it.section == ShopSection.Dairy })) }
        val txt = n("هات نص كيلو جبنة رومي وربع لانشون وكرتونة بيض وطماطم بعشرين جنيه ودوا الضغط ضروري", "Half a kilo of roumy cheese, a tray of eggs, 2 packs of pasta")
        shot("$k-s05") { Over({ S(g) }) { ShoppingSheetContent(g.copy(sheet = ShopSheet.Write(txt, parse(txt, words)))) {} } }
        shot("$k-s06") { Over({ S(g) }) { ShoppingSheetContent(g.copy(sheet = ShopSheet.NewItem(n("كريمة لوتس", "Lotus spread")))) {} } }
        shot("$k-s07") { S(gm.copy(view = ShopView.List)) }
        shot("$k-s08") { Over({ S(gm.copy(view = ShopView.List)) }) { ShoppingSheetContent(gm.copy(sheet = ShopSheet.Where(setOf(ShopPlace.Grocery, ShopPlace.Greengrocer, ShopPlace.Bakery)))) {} } }
        val trip = gm.copy(view = ShopView.Trip, list = L.copy(items = many.map { if (it.id == "3") it.copy(got = true, tripId = "t") else it }, trips = listOf(ShopTrip("t", "me", true, listOf(ShopPlace.Grocery, ShopPlace.Greengrocer, ShopPlace.Bakery)))))
        shot("$k-s09") { S(trip) }
        val sw = listOf("cottage-cheese", "white-cheese", "flamenco-cheese").mapNotNull { cat[it] }.ifEmpty { cat.items.filter { it.section == ShopSection.Dairy }.take(3) }
        shot("$k-s10") { Over({ S(trip) }) { ShoppingSheetContent(trip.copy(sheet = ShopSheet.Missing("5", sw, sw[0].key))) {} } }
        shot("$k-s11") { Over({ S(trip) }) { ShoppingSheetContent(trip.copy(sheet = ShopSheet.Cost("420"))) {} } }
        shot("$k-s12") { S(g.copy(list = L.copy(isHome = false))) }
        shot("$k-s13") { val q = n("نص كيلو جبنة رومي وبيض", "2 kg tomatoes, eggs"); S(g.copy(query = q, sentence = parse(q, words), shelf = emptyList(), toast = HomeToast(1, n("سألنا ماما", "Asked Mum"), n("الرد هيوصلك هنا", "The answer will show up here"), Face("mm", "M", "x")))) }
        shot("$k-s14") { S(g.copy(list = L.copy(due = listOf("milk", "rice"), trips = listOf(ShopTrip("t", "k", false, listOf(ShopPlace.Grocery)))))) }
        shot("$k-p1") { HomeSettingsContent(HomeSettingsUiState(false, prefs = HomePrefs(items = false), homes = listOf(HomeOverview("g", L.name, "EGP", 0, emptyList(), null, false, null)), shoppingOn = true, billsOn = true, urgentOn = true, suggestOn = true)) {} }
        val mem = listOf(HomeMember("m1", "me", ppl[0].name, "x", true), HomeMember("m3", "k", ppl[2].name, null, false), HomeMember("m4", "s", ppl[3].name, "x", false), HomeMember("m2", "mm", ppl[1].name, "x", false))
        fun b(id: String, kind: String, c: Long?, d: Int, who: List<String>, sh: Boolean = false, paid: List<BillPayment> = emptyList(), us: Boolean = false, cl: String? = null, prev: Long? = null) = HomeBill(id, kind, cat.bill(kind)!!.name, c, "2027-01-0${(d + 1).coerceIn(1, 9)}", true, sh, us, true, "mm", cl, 1, prev, false, who, paid, d)
        val B = HomeBills(true, true, "EGP", "2026-12-31", listOf(b("1", "elec", 56000, 1, listOf("m1", "m3"), prev = 54000), b("2", "net", 42000, 2, listOf("m3")), b("3", "school", 120000, 5, listOf("m1", "m4"), true, listOf(BillPayment("m4", 60000))), b("4", "door", 20000, 6, listOf("m2")), b("5", "inst", 150000, 12, listOf("m1"), us = true)), listOf(PaidBill("gas", cat.bill("gas")!!.name, 38000, listOf("m3"))), mem)
        val bs = HomeBillsUiState(false, null, L.name, cat, B)
        @Composable fun Bl(s: HomeBillsUiState) = HomeBillsContent(s, tabs, {}) {}
        shot("$k-b01", h = 1500) { Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val nb = NextBill("1", "elec", cat.bill("elec")!!.name, 56000, 1, 1, true, false, false, listOf(BillPerson("A", true), BillPerson(ppl[2].name, false)))
            HomeGroupCards(HomeOverview("g", L.name, "EGP", 3, listOf("baladi-bread", "tomatoes", "eggs"), null, false, nb, 1), cat, true, true) { _, _ -> }
            HomeGroupCards(HomeOverview("g", L.name, "EGP", 0, emptyList(), ppl[2].name, false, nb.copy(isMine = false, claimedBy = BillPerson(ppl[2].name, false)), 1), cat, true, true) { _, _ -> }
            HomeStartCard(cat, {}, {}) } }
        shot("$k-b02", h = 1500) { Bl(bs) }
        shot("$k-b03") { Over({ Bl(bs) }) { HomeBillsSheetContent(bs.copy(sheet = BillSheet.Kinds)) {} } }
        val dr = HomeBillDraft(null, "water", cat.bill("water")!!.name, null, "2027-01-05", people = listOf("m3", "m4"))
        shot("$k-b04") { Over({ Bl(bs) }) { HomeBillsSheetContent(bs.copy(sheet = BillSheet.Edit(dr, "300"))) {} } }
        shot("$k-b05") { Over({ Bl(bs) }) { HomeBillsSheetContent(bs.copy(sheet = BillSheet.Info("1"))) {} } }
        shot("$k-b06") { Bl(bs.copy(toast = HomeToast(1, n("ماما وكريم عرفوا إنك هتدفعها", "Mum and Karim know you're paying it"), n("ومش هنفكّر حد غيرك", "Only you get reminders now"), Face("me", "A", "x")), bills = B.copy(bills = listOf(b("1", "elec", 56000, 1, listOf("m1", "m3"), cl = "m1"), b("2", "net", null, -3, listOf("m3")))))) }
        shot("$k-b07") { Over({ Bl(bs) }) { HomeBillsSheetContent(bs.copy(sheet = BillSheet.Info("3"))) {} } }
        shot("$k-b08") { Over({ Bl(bs) }) { HomeBillsSheetContent(bs.copy(bills = B.copy(bills = listOf(b("1", "water", 30000, 5, listOf("m3", "m4")))), sheet = BillSheet.Remind("1"))) {} } }
        shot("$k-b09") { Over({ Bl(bs) }) { HomeBillsSheetContent(bs.copy(sheet = BillSheet.Pay("1", "560"))) {} } }
        shot("$k-b10") { Bl(bs.copy(bills = HomeBills(true, true, "EGP", "2026-12-31", members = mem))) }
    }
    kotlin.system.exitProcess(0)
}
