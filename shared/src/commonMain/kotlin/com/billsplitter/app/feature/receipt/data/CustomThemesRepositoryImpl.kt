/**
 * CustomThemesRepositoryImpl
 *
 * Custom receipt themes (Pro) stored server-side via RPCs.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.data

import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme
import com.billsplitter.app.feature.receipt.domain.repository.CustomThemesRepository
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

class CustomThemesRepositoryImpl(private val store: KeyValueStore) : CustomThemesRepository {
    override fun list(): List<ReceiptTheme> {
        val raw = store.getString(KEY) ?: return emptyList()
        val arr = runCatching { Json.parseToJsonElement(raw) as? JsonArray }.getOrNull() ?: return emptyList()
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            fun s(k: String) = (o[k] as? JsonPrimitive)?.contentOrNull
            fun c(k: String) = o[k]?.jsonPrimitive?.longOrNull
            ReceiptTheme(
                id = s("id") ?: return@mapNotNull null, nameAr = s("name").orEmpty().ifBlank { tr("ثيمي", "My theme") },
                paper = c("paper") ?: return@mapNotNull null, ink = c("ink") ?: return@mapNotNull null, accent = c("accent") ?: return@mapNotNull null,
                emojis = s("emojis").orEmpty().split(' ').filter { it.isNotBlank() }, stamp = s("stamp").orEmpty().ifBlank { tr("تم الدفع", "PAID") },
                pro = true, custom = true,
            )
        }
    }

    override fun save(theme: ReceiptTheme) {
        val all = list().filterNot { it.id == theme.id } + theme
        write(all)
    }

    override fun delete(id: String) = write(list().filterNot { it.id == id })

    private fun write(all: List<ReceiptTheme>) {
        val arr = buildJsonArray {
            all.forEach { t ->
                add(buildJsonObject {
                    put("id", t.id); put("name", t.nameAr); put("paper", t.paper); put("ink", t.ink); put("accent", t.accent)
                    put("emojis", t.emojis.joinToString(" ")); put("stamp", t.stamp)
                })
            }
        }
        store.putString(KEY, arr.toString())
    }

    private companion object { const val KEY = "receipt_custom_themes" }
}
