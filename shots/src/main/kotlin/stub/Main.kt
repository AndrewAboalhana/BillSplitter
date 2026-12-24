package stub
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.Density
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.core.ui.*
import com.billsplitter.app.feature.groups.domain.model.Member
import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import com.billsplitter.app.feature.settle.domain.model.*
import com.billsplitter.app.feature.settle.presentation.*
import java.io.File
fun shot(n: String, h: Int = 1325, c: @Composable () -> Unit) = try {
    val s = ImageComposeScene(562, h, Density(1.44f)) { AppTheme { c() } }
    var t = 0L; repeat(60) { s.render(t); t += 16_000_000 }
    File("out/$n.png").writeBytes(s.render(t).encodeToData()!!.bytes); s.close()
} catch (e: Throwable) { println("FAIL $n"); e.printStackTrace() }
fun main() {
    File("out").mkdirs()
    for (lang in AppLanguage.entries) for (dark in listOf(true, false)) {
        I18n.lang = lang; AppColors.isDark = dark; val ar = lang == AppLanguage.Ar; val k = "${lang.name}_${if (dark) "D" else "L"}"
        fun n(a: String, e: String) = if (ar) a else e
        fun m(name: String, photo: Boolean = false, ghost: Boolean = false, pay: String? = null) = Member(name, name, ghost, false, false, 0, pay, avatarUrl = if (photo) "x" else null)
        val sahel = n("رحلة الساحل", "Sahel trip"); val flat = n("الشقة", "The flat"); val sn = SnackbarHostState()
        val c = SettleClaim("c", "a", "b", 5000, true)
        val sara = SettleLine("g", sahel, "EGP", m(n("سارة", "Sara"), true, pay = "sara@instapay"), 10000, SettleKind.Pay)
        val full = SettleUiState(isLoading = false, owedCents = 17000, oweCents = 15000, settledNames = listOf(n("العشوات", "Dinners")), cards = listOf(
            SettleCard("g", sahel, "sparkle", "EGP", -15000, listOf(sara, SettleLine("g", sahel, "EGP", m(n("عمر", "Omar")), 5000, SettleKind.PayWaiting, c))),
            SettleCard("f", flat, "home", "EGP", 17000, listOf(SettleLine("f", flat, "EGP", m(n("كريم", "Karim"), true), 10000, SettleKind.Owed), SettleLine("f", flat, "EGP", m(n("مينا", "Mina"), ghost = true), 7000, SettleKind.Owed)))))
        shot("${k}_1all") { SettleContent(full, sn) {} }
        shot("${k}_2answer") { SettleContent(SettleUiState(isLoading = false, owedCents = 1003333, cards = listOf(SettleCard("g", n("رحلة الساحل الشمالي مع صحاب الجامعة", "North coast trip with the college friends"), "receipt", "EGP", 1003333, listOf(
            SettleLine("g", sahel, "EGP", m(n("أندرو", "Andrew")), 10000, SettleKind.Answer, c), SettleLine("g", sahel, "EGP", m(n("عبد الرحمن محمد عبد العزيز", "Abdelrahman Mohamed Abdelaziz"), true), 993333, SettleKind.Owed, remindedToday = true))))), sn) {} }
        shot("${k}_3empty") { SettleContent(SettleUiState(isLoading = false), sn) {} }
        shot("${k}_4sheet", 720) { Box(Modifier.fillMaxSize().background(AppColors.Card).padding(top = 24.dp())) { PaidSheet(sara) {} } }
        shot("${k}_5ghost", 720) { Box(Modifier.fillMaxSize().background(AppColors.Card).padding(top = 24.dp())) { PaidSheet(sara.copy(person = m(n("مينا", "Mina"), ghost = true))) {} } }
        shot("${k}_6wait", 1000) { SettleContent(full.copy(waiting = full.cards[0].lines[1]), sn) {} }
        shot("${k}_7load", 1000) { SettleContent(SettleUiState(), sn) {} }
    }
    kotlin.system.exitProcess(0)
}
private fun Int.dp() = androidx.compose.ui.unit.Dp(this.toFloat())
