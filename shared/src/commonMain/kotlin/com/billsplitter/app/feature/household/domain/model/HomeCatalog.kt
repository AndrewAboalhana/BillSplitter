/**
 * HomeCatalog — the pictures-and-names list shipped with the app (home_catalog.json) + the items a home added itself.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.model

import com.billsplitter.app.core.i18n.tr

/** Where it is bought; [key] is what the server stores. */
enum class ShopPlace(val key: String) {
    Grocery("grocery"), Greengrocer("veg"), Bakery("bakery"), Butcher("butcher"), Fishmonger("fish"), Spices("attar"), Pharmacy("pharmacy"), Other("home");
    companion object { fun of(key: String): ShopPlace = entries.firstOrNull { it.key == key } ?: Grocery }
}

fun ShopPlace.label(): String = when (this) {
    ShopPlace.Grocery -> tr("السوبر ماركت", "Supermarket"); ShopPlace.Greengrocer -> tr("الخضري", "Greengrocer"); ShopPlace.Bakery -> tr("الفرن", "Bakery")
    ShopPlace.Butcher -> tr("الجزار", "Butcher"); ShopPlace.Fishmonger -> tr("السمّاك", "Fishmonger"); ShopPlace.Spices -> tr("العطار", "Spice shop")
    ShopPlace.Pharmacy -> tr("الصيدلية", "Pharmacy"); ShopPlace.Other -> tr("مكان تاني", "Somewhere else")
}

/** Shelves of the full list, in the order they are shown. */
enum class ShopSection(val key: String) {
    Vegetables("veg"), Fruit("fruit"), Bakery("bakery"), Dairy("dairy"), Meat("meat"), Fish("fish"), Pantry("pantry"), Breakfast("spread"), Spices("spice"),
    Hot("hot"), Drinks("drinks"), Snacks("snack"), Frozen("frozen"), Cleaning("clean"), Paper("paper"), Care("care"), Baby("baby"), Pharmacy("pharm"), Household("home");
    companion object { fun of(key: String): ShopSection = entries.firstOrNull { it.key == key } ?: Household }
}

fun ShopSection.label(): String = when (this) {
    ShopSection.Vegetables -> tr("خضار", "Vegetables"); ShopSection.Fruit -> tr("فاكهة", "Fruit"); ShopSection.Bakery -> tr("مخبوزات", "Bakery"); ShopSection.Dairy -> tr("ألبان وبيض", "Dairy & eggs")
    ShopSection.Meat -> tr("لحمة وفراخ", "Meat"); ShopSection.Fish -> tr("سمك", "Fish"); ShopSection.Pantry -> tr("بقالة", "Groceries"); ShopSection.Breakfast -> tr("فطار", "Breakfast")
    ShopSection.Spices -> tr("توابل وعطارة", "Spices"); ShopSection.Hot -> tr("شاي وقهوة", "Tea & coffee"); ShopSection.Drinks -> tr("مشروبات", "Drinks"); ShopSection.Snacks -> tr("تسالي وحلويات", "Snacks")
    ShopSection.Frozen -> tr("مجمدات", "Frozen"); ShopSection.Cleaning -> tr("منظفات", "Cleaning"); ShopSection.Paper -> tr("ورقيات ومطبخ", "Paper & kitchen"); ShopSection.Care -> tr("عناية شخصية", "Personal care")
    ShopSection.Baby -> tr("بيبي", "Baby"); ShopSection.Pharmacy -> tr("صيدلية", "Pharmacy"); ShopSection.Household -> tr("حاجات البيت", "Household")
}

/** One shape of a picture, in a 64 x 64 box: SVG path data + "#rrggbb" fill / stroke ("" = none). */
data class ArtShape(val path: String, val fill: String, val alpha: Float, val stroke: String = "", val strokeWidth: Float = 0f, val round: Boolean = false, val dash: List<Float> = emptyList(), val evenOdd: Boolean = false)

data class CatalogItem(
    val key: String, val nameAr: String, val nameEn: String, val measure: Measure, val place: ShopPlace, val section: ShopSection?, val aliases: List<String> = emptyList(),
    /** Tile tint, "#rrggbb". */
    val tint: String = "#E2AE6C", val art: List<ArtShape> = emptyList(), val photoVersion: Int = 0,
) {
    /** Added by this home ("c:<id>"), not part of the shipped list. */
    val isOwn: Boolean get() = key.startsWith("c:")
    val name: String get() = tr(nameAr, nameEn)
}

/** Picture of a kind of bill ("elec", "rent"...). */
data class BillKind(val key: String, val nameAr: String, val nameEn: String, val tint: String, val art: List<ArtShape>) { val name: String get() = tr(nameAr, nameEn) }

data class HomeCatalog(val items: List<CatalogItem>, val billKinds: List<BillKind>) {
    private val byKey = items.associateBy { it.key }
    private val bills = billKinds.associateBy { it.key }
    operator fun get(key: String): CatalogItem? = byKey[key]
    fun bill(key: String): BillKind? = bills[key]
}
