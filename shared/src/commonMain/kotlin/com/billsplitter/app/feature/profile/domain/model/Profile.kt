/**
 * Profile models
 *
 * Own profile (private stats included) and the public read of someone else (no money/places/friends).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.domain.model

import com.billsplitter.app.core.i18n.tr

data class Badge(val key: String, val got: Boolean, val progress: Int, val goal: Int) {
    val emoji: String get() = when (key) {
        "first_expense" -> "🧾"; "ten_expenses" -> "🔟"; "same_day" -> "⚡"; "squad" -> "👥"; "settler" -> "🤝"; "streak4" -> "🔥"; else -> "⭐"
    }
    val label: String get() = when (key) {
        "first_expense" -> tr("أول مصروف", "First expense")
        "ten_expenses" -> tr("أول ١٠ مصاريف", "First 10 expenses")
        "same_day" -> tr("بيسوّي في نفس اليوم", "Settles same day")
        "squad" -> tr("جروب الـ ٥ نجوم", "Squad of 5")
        "settler" -> tr("سوّى ٥ مرات", "Settled 5 times")
        "streak4" -> tr("٤ أسابيع ورا بعض", "4-week streak")
        else -> key
    }
}

/** Pro preset titles — no free text, so nothing to moderate. Keys mirror profile_titles() in SQL. */
enum class ProfileTitle(val key: String, val emoji: String, private val ar: String, private val en: String) {
    PizzaKing("pizza_king", "🍕", "ملك البيتزا", "Pizza king"),
    AlwaysPays("always_pays", "💸", "بيدفع دايماً", "Always pays"),
    Calculator("calculator", "🧮", "الآلة الحاسبة", "The calculator"),
    Foodie("foodie", "🍔", "الفودي", "Foodie"),
    Coffee("coffee_addict", "☕", "مدمن قهوة", "Coffee addict"),
    TripBoss("trip_boss", "🏖️", "زعيم الرحلات", "Trip boss"),
    Fair("fair_splitter", "⚖️", "بيقسم بالعدل", "Fair splitter"),
    NightOwl("night_owl", "🌙", "سهران دايماً", "Night owl");

    val label: String get() = "$emoji ${tr(ar, en)}"

    companion object { fun of(key: String?): ProfileTitle? = entries.firstOrNull { it.key == key } }
}

/** Pro card colors (forest is the default). */
enum class ProfileAccent(val key: String, val card: Long, val glow: Long) {
    Forest("forest", 0xFF0F3D2E, 0xFF1F8A70),
    Night("night", 0xFF14213D, 0xFF3A5A9A),
    Sunset("sunset", 0xFF4A1F1A, 0xFFC2462B),
    Ocean("ocean", 0xFF0B3440, 0xFF1C8AA6),
    Rose("rose", 0xFF3D1630, 0xFFA3477E);

    companion object { fun of(key: String?): ProfileAccent = entries.firstOrNull { it.key == key } ?: Forest }
}

data class ProfileStats(
    val expenses: Int = 0,
    val streak: Int = 0,
    val level: Int = 1,
    val levelProgress: Float = 0f,
    val badges: List<Badge> = emptyList(),
) {
    val badgesGot: Int get() = badges.count { it.got }
}

data class MyProfile(
    val id: String,
    val name: String,
    val username: String?,
    val email: String?,
    val title: ProfileTitle?,
    val accent: ProfileAccent,
    val avatarUrl: String?,
    val isPrivate: Boolean,
    val instapay: String,
    val isPro: Boolean,
    val since: Int,
    val groups: Int,
    val friends: Int,
    val monthCents: Long,
    val prevMonthCents: Long,
    val topPartner: String?,
    val stats: ProfileStats,
)

data class SharedGroup(val id: String, val name: String, val icon: String, val members: Int)

data class PublicProfile(
    val id: String,
    val name: String,
    val username: String,
    val avatarUrl: String?,
    val isPro: Boolean,
    val title: ProfileTitle?,
    val accent: ProfileAccent,
    val since: Int,
    val instapay: String?,
    val sharedGroups: List<SharedGroup>,
    val isMe: Boolean,
    val stats: ProfileStats,
)

data class ProfileEdit(
    val name: String,
    val username: String,
    val title: ProfileTitle?,
    val accent: ProfileAccent?,
    val isPrivate: Boolean,
)

enum class ReportReason(val key: String) { Name("name"), Photo("photo"), Spam("spam"), Other("other") }
