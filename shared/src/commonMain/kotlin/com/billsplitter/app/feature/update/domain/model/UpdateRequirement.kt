/**
 * UpdateRequirement
 *
 * Result of comparing this build with the server's app_config row:
 * [None] = up to date (or check failed — we never block offline), [Optional] = newer build exists (dismissible),
 * [Required] = this build is below min_version (blocking screen).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.update.domain.model

sealed interface UpdateRequirement {
    data object None : UpdateRequirement
    data class Optional(val storeUrl: String, val message: String) : UpdateRequirement
    data class Required(val storeUrl: String, val message: String) : UpdateRequirement
    /** Server maintenance: the app shows a blocking screen with [message] and a retry. */
    data class Maintenance(val message: String) : UpdateRequirement
}

/**
 * One platform row of public.app_config. [flags]: feature switches from the server (a missing key = on).
 * [bannerAr]/[bannerEn]: maintenance / announcement strip on Home (blank = none; [bannerUntilMs] 0 = no end).
 */
data class AppConfig(
    val minVersion: Int, val latestVersion: Int, val storeUrl: String, val messageAr: String, val messageEn: String,
    val flags: Map<String, Boolean> = emptyMap(),
    val bannerAr: String = "", val bannerEn: String = "", val bannerWarning: Boolean = false, val bannerUntilMs: Long = 0,
    val supportEmail: String = "",
    val maintenance: Boolean = false, val maintenanceAr: String = "", val maintenanceEn: String = "",
    /** Per-flag rollout: percent of users, allow-listed user ids, minimum app version. */
    val rollouts: Map<String, FlagRollout> = emptyMap(),
    /** Free-form values from the dashboard (strings / numbers as text). */
    val values: Map<String, String> = emptyMap(),
    /** "New" / "Beta" next to a feature, set from the dashboard. */
    val labels: Map<String, FeatureLabel> = emptyMap(),
) {
    /** Label of [flag] on ISO day [today] (it disappears by itself after its last day). */
    fun label(flag: String, today: String): FeatureLabelKind? = labels[flag]?.takeIf { it.until == null || today <= it.until }?.kind

    /** Global switch only (no user context). */
    fun isOn(flag: String): Boolean = flags[flag] ?: true

    /** Same rules as the server's feature_on(): switch → maintenance → allow-list → min version → percent. */
    fun isOn(flag: String, userId: String?, versionCode: Int): Boolean {
        if (maintenance || flags[flag] == false) return false
        if (flag in Flags.CLOSED_UNTIL_CONFIGURED && flag !in flags && flag !in rollouts) return false
        val r = rollouts[flag] ?: return true
        if (userId != null && userId in r.users) return true
        if (versionCode < r.minVersion) return false
        if (r.percent >= 100) return true
        return userId != null && com.billsplitter.app.core.config.Rollout.bucket(flag, userId) < r.percent
    }
}

enum class FeatureLabelKind(val key: String) { New("new"), Beta("beta") }
data class FeatureLabel(val kind: FeatureLabelKind, /** Last ISO day it shows; null = until removed. */ val until: String? = null)

data class FlagRollout(val percent: Int = 100, val users: Set<String> = emptySet(), val minVersion: Int = 0)

/** Known flag keys (columns of app_config.flags). */
object Flags {
    const val SCAN = "scan"
    const val GROUPS = "groups"
    const val OFFERS = "offers"
    const val PRO = "pro"
    const val PROFILES = "profiles"
    const val PROFILE_SEARCH = "profile_search"
    const val SHARE_CARD = "share_card"
    const val RECEIPT_STUDIO = "receipt_studio"
    const val MEMORIES = "memories"
    /** «قسمتك», one switch each: both ship at 0 % rollout; the server also refuses the RPC while its switch is off. */
    const val RECAP_YEAR = "recap_year"
    const val RECAP_MONTH = "recap_month"
    /** «تحليلك» (the server refuses its RPC while off) and «ملخص الجروب»; both ship at 0 % rollout. */
    const val ANALYSIS = "analysis"
    const val GROUP_SUMMARY = "group_summary"
    /** «بيتنا»: both ship at 0 % and the server refuses their calls while off. The parts below pause one piece alone. */
    /** New features stay hidden until the dashboard has a line for them (an old server, or the config didn't load yet). */
    val CLOSED_UNTIL_CONFIGURED = setOf("home_shopping", "home_bills", "home_urgent", "home_suggest", "home_voice", "home_ai", "home_widget")
    const val HOME_SHOPPING = "home_shopping"
    const val HOME_BILLS = "home_bills"
    const val HOME_URGENT = "home_urgent"
    const val HOME_SUGGEST = "home_suggest"
    const val HOME_VOICE = "home_voice"
    const val HOME_AI = "home_ai"
    const val HOME_WIDGET = "home_widget"
}
