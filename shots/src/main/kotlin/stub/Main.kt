package stub
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.*
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.feature.recap.domain.model.*
import com.billsplitter.app.feature.recap.presentation.*
import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import kotlinx.coroutines.runBlocking
import java.io.File
fun f(n: String, w: FontWeight) = Font(File("../shared/src/commonMain/composeResources/font/readex_$n.ttf"), w)
val fam = FontFamily(f("regular", FontWeight.Normal), f("medium", FontWeight.Medium), f("semibold", FontWeight.SemiBold), f("bold", FontWeight.Bold))
@Composable fun Theme(c: @Composable () -> Unit) {
    val b = TextStyle(fontFamily = fam)
    CompositionLocalProvider(LocalLayoutDirection provides if (I18n.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(typography = Typography(bodyMedium = b.copy(fontSize = 15.sp), bodySmall = b.copy(fontSize = 13.sp), titleLarge = b.copy(fontSize = 20.sp))) { c() }
    }
}
fun save(name: String, img: org.jetbrains.skia.Image) = File("out/$name.png").writeBytes(img.encodeToData()!!.bytes)
fun main() {
    File("out").mkdirs()
    val litM = mapOf(1 to listOf(9,24),2 to listOf(5,13,20),3 to listOf(6,13,20,27),4 to listOf(10,24),5 to listOf(8,15,29),6 to listOf(5,12,19,26),7 to listOf(3,10,17,31),8 to listOf(6,7,8,14,21),9 to listOf(4,11,25),10 to listOf(9,22),11 to listOf(6,13,20),12 to listOf(2,4,5,10,11,17,18,20,22))
    val days = litM.flatMap { (m, l) -> l.map { RecapDay(m, it, if (m == 10 && it == 22) 4 else 1) } }
    val money = listOf(620,740,1480,690,1120,1310,1760,3240,1240,2380,2040,1840); val cnt = listOf(2,3,4,2,3,4,4,5,3,5,3,9)
    fun rec(ar: Boolean, pro: Boolean, m: Int?): Recap {
        fun n(a: String, e: String) = if (ar) a else e
        return Recap(RecapPeriod(2026, m), pro, n("أندرو", "Andrew"), null, if (m == null) 47 else 9, 5, if (m == null) 17 else 3, 45, 31, 2, 5, if (m == null) 44 else 9,
            if (m == null) RecapPersona.Bank else RecapPersona.Settler, RecapCount(if (m == null) n("كريم", "Karim") else n("سارة", "Sara"), if (m == null) 23 else 5), RecapCount(if (m == null) n("ركنة", "Rokna") else n("زوبا", "Zooba"), 14),
            if (m == null) days else days.filter { it.month == m }, 8, if (m == null) 1846000 else 184000, if (m == null) RecapDay(10, 22, 4) else RecapDay(12, 22, 1), n("زوبا", "Zooba"), 3,
            money.mapIndexed { i, v -> RecapMonth(cnt[i], v * 100L) },
            listOf("كريم" to "Karim", "سارة" to "Sara", "مينا" to "Mina", "نور" to "Nour", "يوسف" to "Youssef", "مريم" to "Mariam").zip(listOf(23, 15, 12, 9, 7, 5)) { a, c -> RecapCount(n(a.first, a.second), c) }, n("نور", "Nour") to 5)
    }
    // White window behind, like the app in light mode: any flash would show here.
    for (pro in listOf(false, true)) {
        val st = RecapUiState(isLoading = false, recap = rec(true, pro, null)); val page = mutableStateOf(0)
        val sc = ImageComposeScene(540, 1130, Density(1.4f)) { Theme { Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.White)) { val l = rememberGraphicsLayer(); RecapShell(st.copy(page = page.value), l) {} } } }
        var t = 0L; sc.render(t); repeat(40) { t += 16_000_000; sc.render(t) }
        for (to in 1..3) { page.value = to; androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            for (k in 0..32) { t += 16_000_000; val im = sc.render(t); if (k % 4 == 0) save("T_${if (pro) "p" else "f"}${to}_${k.toString().padStart(2, '0')}", im) } }
        sc.close()
    }
    for (lang in AppLanguage.entries) {
        I18n.lang = lang; val ar = lang == AppLanguage.Ar
        for ((pro, m) in listOf(false to null, true to null, false to 12, true to 12)) {
            val st = RecapUiState(isLoading = false, recap = rec(ar, pro, m))
            st.pages.forEachIndexed { i, p ->
                try {
                    var layer: GraphicsLayer? = null
                    val sc = ImageComposeScene(540, 1130, Density(1.4f)) { Theme { layer = rememberGraphicsLayer(); RecapShell(st.copy(page = i), layer!!) {} } }
                    sc.render(0); sc.render(500_000_000); val img = sc.render(2_600_000_000)
                    save("${lang.name}_$p", img)
                    if (p in listOf(RecapPage.YearShare, RecapPage.ProShare, RecapPage.Month, RecapPage.ProAlbum) && ar)
                        javax.imageio.ImageIO.write(runBlocking { layer!!.toImageBitmap() }.toAwtImage(), "png", File("out/STORY_$p.png"))
                    sc.close()
                } catch (e: Throwable) { println("FAIL $lang $p"); e.printStackTrace() }
            }
        }
        val sc = ImageComposeScene(540, 900, Density(1.4f)) { Theme { Column(Modifier.fillMaxSize().background(AppColors.Bg).padding(20.dp), Arrangement.spacedBy(16.dp)) {
            RecapHomeCard(RecapCard(RecapPeriod(2026), 47, 0, false)) {}; RecapHomeCard(RecapCard(RecapPeriod(2026), 47, 0, true)) {}
            RecapHomeCard(RecapCard(RecapPeriod(2026, 12), 9, 0, true)) {}; RecapHomeCard(RecapCard(RecapPeriod(2026), 3, 2, false)) {} } } }
        AppColors.isDark = false; sc.render(0); save("${lang.name}_Home", sc.render(1_500_000_000)); sc.close()
    }
    kotlin.system.exitProcess(0)
}
