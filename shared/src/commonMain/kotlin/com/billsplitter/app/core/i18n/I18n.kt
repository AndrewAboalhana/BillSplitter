/**
 * I18n
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.billsplitter.app.feature.settings.domain.model.AppLanguage

/**
 * Light in-code localisation. [lang] is Compose snapshot state, so any composable that calls [tr]
 * recomposes when the language changes; ViewModels get the language that is current when they call it.
 * Never call [tr] in a top-level `val`/`const`/enum constructor: it would freeze the language at class-init time.
 */
object I18n {
    var lang by mutableStateOf(AppLanguage.Ar)
    val isRtl: Boolean get() = lang == AppLanguage.Ar
}

/** Arabic or English text for the current language. Keep `${}` placeholders identical in both. */
fun tr(ar: String, en: String): String = if (I18n.lang == AppLanguage.En) en else ar
