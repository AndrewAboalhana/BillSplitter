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
) {
    fun isOn(flag: String): Boolean = flags[flag] ?: true
}

/** Known flag keys (columns of app_config.flags). */
object Flags {
    const val SCAN = "scan"
    const val GROUPS = "groups"
    const val OFFERS = "offers"
    const val PRO = "pro"
}
