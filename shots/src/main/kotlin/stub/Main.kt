package stub
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.core.ui.*
import com.billsplitter.app.feature.assign.presentation.*
import com.billsplitter.app.feature.bill.domain.model.*
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.groups.domain.model.Member
import com.billsplitter.app.feature.groups.presentation.*
import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import java.io.File
fun shot(n: String, h: Int = 1260, c: @Composable () -> Unit) = try {
    val s = ImageComposeScene(562, h, Density(1.44f)) { AppTheme { c() } }
    var t = 0L; repeat(60) { s.render(t); t += 16_000_000 }
    File("out/$n.png").writeBytes(s.render(t).encodeToData()!!.bytes); s.close()
} catch (e: Throwable) { println("FAIL $n"); e.printStackTrace() }
fun main() {
    File("out").mkdirs()
    for (lang in AppLanguage.entries) for (dark in listOf(true, false)) {
        I18n.lang = lang; AppColors.isDark = dark; val ar = lang == AppLanguage.Ar; val k = "${lang.name}_${if (dark) "D" else "L"}"
        fun n(a: String, e: String) = if (ar) a else e
        val p3 = listOf(Person("a", n("أندرو", "Andrew"), "", 0, true, "x"), Person("b", n("أندرو", "andrew"), "", 1), Person("c", n("سارة", "Sara"), "", 2))
        val p8 = p3.take(1) + listOf("كريم" to "Karim", "سارة" to "Sara", "مينا" to "Mina", "نور" to "Nour", "يوسف" to "Youssef", "مريم" to "Mariam", "بيتر" to "Peter Alexander").mapIndexed { i, v -> Person("p$i", n(v.first, v.second), "", i) }
        val its = listOf(BillItem("i0", n("برجر", "Burger"), 120.0), BillItem("i1", n("بيتزا مارجريتا حجم عائلي", "Margherita pizza family size"), 180.0), BillItem("i2", n("عصير", "Juice"), 60.0))
        fun st(b: Bill) = AssignUiState(bill = b, shares = CalculateSharesUseCase()(b).associate { it.person.id to it.total })
        val b1 = Bill(its, p3, mapOf("i0" to setOf("a"), "i1" to setOf("a", "b", "c")), serviceRate = 12.0, vatRate = 14.0)
        val sn = SnackbarHostState()
        shot("${k}_1pick") { GroupItemSplitContent(st(b1), sn) {} }
        val u = listOf(BillItem("i0", n("كولا", "Cola"), 90.0, 3), BillItem("i1", n("بيتزا", "Pizza"), 180.0, 2))
        shot("${k}_2units", 1500) { GroupItemSplitContent(st(Bill(u, p3, mapOf("i0" to setOf("a", "b", "c"), "i1#0" to setOf("a", "c"), "i1#1" to emptySet()))).copy(expanded = setOf("i1")), sn) {} }
        val big = Bill(its, p8, mapOf("i0" to setOf("a", "p1"), "i1" to p8.map { it.id }.toSet(), "i2" to setOf("p0")))
        shot("${k}_3big", 1700) { GroupItemSplitContent(st(big), sn) {} }
        shot("${k}_4edit") { GroupItemSplitContent(st(b1).copy(editor = ItemEditor(u[1])), sn) {} }
        val mem = p3.map { Member(it.id, it.name, false, it.isMe, it.isMe, 0, avatarUrl = it.avatarUrl) }
        val f = AddExpenseUiState(members = mem, title = n("عشا الجمعة", "Friday dinner"), amountText = "360.00", paidById = "a", participantIds = setOf("a", "b", "c"), byItems = true, itemSplits = mapOf("a" to 18000L, "b" to 6000L, "c" to 12000L),
            itemNames = mapOf("a" to listOf(its[0].name, its[1].name), "b" to listOf(its[1].name), "c" to listOf(its[1].name, its[2].name)), itemCount = 3, hasItemSplit = true)
        shot("${k}_5form", 1400) { AddExpenseContent(f, sn) {} }
        shot("${k}_6equal", 1400) { AddExpenseContent(f.copy(byItems = false), sn) {} }
        shot("${k}_7left", 1300) { AddExpenseContent(f.copy(itemSplits = null, itemsLeft = 1), sn) {} }
        shot("${k}_8ask") { AddExpenseContent(f.copy(confirmRescan = true), sn) {} }
    }
    kotlin.system.exitProcess(0)
}
