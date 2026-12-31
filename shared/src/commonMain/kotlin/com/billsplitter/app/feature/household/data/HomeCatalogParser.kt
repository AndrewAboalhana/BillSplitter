/**
 * HomeCatalogParser — home_catalog.json (built by tools/home-catalog/build.py) → [HomeCatalog].
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.data

import com.billsplitter.app.feature.household.domain.model.ArtShape
import com.billsplitter.app.feature.household.domain.model.BillKind
import com.billsplitter.app.feature.household.domain.model.CatalogItem
import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.model.Measure
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.ShopSection
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal fun parseHomeCatalog(json: String): HomeCatalog {
    val o = Json.parseToJsonElement(json) as JsonObject
    fun rows(k: String) = (o[k] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
    return HomeCatalog(
        items = rows("items").map { i ->
            CatalogItem(
                i.text("k"), i.text("ar"), i.text("en"), Measure.of(i.text("u")), ShopPlace.of(i.text("p")), ShopSection.of(i.text("s")),
                (i["a"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }, i.text("c"), i.art(),
            )
        },
        billKinds = rows("bills").map { BillKind(it.text("k"), it.text("ar"), it.text("en"), it.text("c"), it.art()) },
    )
}

private fun JsonObject.text(k: String): String = (this[k] as? JsonPrimitive)?.contentOrNull.orEmpty()

/** [path, fill, alpha, stroke, width, round, [dash], evenodd]: trailing defaults are left out. */
private fun JsonObject.art(): List<ArtShape> = (this["g"] as? JsonArray).orEmpty().mapNotNull { s ->
    val r = s as? JsonArray ?: return@mapNotNull null
    fun str(i: Int) = (r.getOrNull(i) as? JsonPrimitive)?.contentOrNull.orEmpty()
    ArtShape(
        path = str(0), fill = str(1), alpha = str(2).toFloatOrNull() ?: 1f, stroke = str(3), strokeWidth = str(4).toFloatOrNull() ?: 0f, round = str(5) == "1",
        dash = (r.getOrNull(6) as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.toFloatOrNull() }, evenOdd = str(7) == "1",
    )
}
