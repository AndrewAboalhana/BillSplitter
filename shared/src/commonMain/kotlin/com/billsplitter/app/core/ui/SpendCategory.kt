/**
 * SpendCategory — what money was spent on; keys come from the server's spend_category().
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import com.billsplitter.app.core.i18n.tr

enum class SpendCategory(val key: String, val icon: AppIcon) {
    Food("food", AppIcon.Utensils),
    Coffee("coffee", AppIcon.Coffee),
    Drinks("drinks", AppIcon.Coffee),
    Dessert("dessert", AppIcon.Sparkle),
    Transport("transport", AppIcon.Car),
    HomeBills("home", AppIcon.Home),
    Groceries("groceries", AppIcon.Tag),
    Fun("fun", AppIcon.Activity),
    Other("other", AppIcon.Receipt);

    val label: String
        get() = when (this) {
            Food -> tr("أكل", "Food")
            Coffee -> tr("قهوة", "Coffee")
            Drinks -> tr("مشروبات", "Drinks")
            Dessert -> tr("حلويات", "Desserts")
            Transport -> tr("مواصلات", "Transport")
            HomeBills -> tr("سكن وفواتير", "Home and bills")
            Groceries -> tr("طلبات البيت", "Groceries")
            Fun -> tr("خروج وترفيه", "Fun")
            Other -> tr("حاجات تانية", "Other")
        }

    companion object { fun of(key: String?): SpendCategory = entries.firstOrNull { it.key == key } ?: Other }
}
