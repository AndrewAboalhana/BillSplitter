package com.billsplitter.app.widget
import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.feature.household.data.parseHomeCatalog
import com.billsplitter.app.feature.household.domain.model.HomeWidgetState
import com.billsplitter.app.feature.settings.domain.model.AppLanguage
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], application = Application::class)
class WidgetShots {
    @Test fun all() {
        val cat = parseHomeCatalog(File("../shared/src/commonMain/composeResources/files/home_catalog.json").readText()); val out = File("../shots/out"); out.mkdirs()
        for (ar in listOf(true, false)) for (night in listOf(false, true)) {
            RuntimeEnvironment.setQualifiers("en-w411dp-h891dp-xxhdpi" + if (night) "-night" else "-notnight".let { "" })
            RuntimeEnvironment.setQualifiers((if (night) "+night" else "+notnight"))
            I18n.lang = if (ar) AppLanguage.Ar else AppLanguage.En; fun n(a: String, e: String) = if (ar) a else e
            val ctx = RuntimeEnvironment.getApplication()
            val s = HomeWidgetState("g", n("بيتنا", "Our home"), ar, true, true, n("بيتنا، فاضل 6 حاجات", "Our home, 6 things left"), 6,
                listOf(HomeWidgetState.Item("1", "baladi-bread", "x", n("10 أرغفة", "10 loaves")), HomeWidgetState.Item("2", "tomatoes", "x", n("كيلو ونص", "1½ kg")), HomeWidgetState.Item("3", "eggs", "x", n("كرتونة", "1 tray")), HomeWidgetState.Item("4", "roumy-cheese", "x", n("ربع كيلو", "¼ kg"))),
                n("كريم بيشتري دلوقتي", "Karim is shopping now"), n("لو ناقصك حاجة ضيفها", "Add anything you need"), n("فاضل 3,280 ج.م الشهر ده", "3,280 EGP left this month"),
                listOf(HomeWidgetState.Bill("1", "elec", n("الكهربا", "Electricity"), n("بكرة", "Tomorrow"), true, false, n("560 ج.م", "560 EGP"), n("إنت أو كريم", "You or Karim"), true), HomeWidgetState.Bill("2", "net", n("النت", "Internet"), n("بعد يومين", "In 2 days"), false, false, n("420 ج.م", "420 EGP"), n("على كريم", "Karim"), false)))
            val k = (if (ar) "ar" else "en") + if (night) "-dark" else "-light"
            fun shot(name: String, st: HomeWidgetState, kind: WidgetKind, w: Int, h: Int) {
                val v = WidgetViews(ctx, cat, st).build(kind, w, h).apply(ctx, FrameLayout(ctx)); val d = 3
                v.measure(View.MeasureSpec.makeMeasureSpec(w * d, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h * d, View.MeasureSpec.EXACTLY)); v.layout(0, 0, w * d, h * d)
                val b = Bitmap.createBitmap(w * d, h * d, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(out, "$k-$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            shot("w1", s.copy(trip = ""), WidgetKind.Shopping, 346, 166); shot("w2", s, WidgetKind.Shopping, 166, 166); shot("w3", s, WidgetKind.Bills, 346, 170); shot("w4", s, WidgetKind.Home, 346, 362)
            shot("w5", HomeWidgetState(rtl = ar), WidgetKind.Home, 346, 166); shot("w6", s.copy(items = emptyList(), count = 0, trip = "", listLine = s.name), WidgetKind.Shopping, 346, 166)
        }
    }
}
