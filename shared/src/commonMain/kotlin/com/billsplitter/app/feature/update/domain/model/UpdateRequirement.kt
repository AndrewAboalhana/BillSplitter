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

/** One platform row of public.app_config. */
data class AppConfig(val minVersion: Int, val latestVersion: Int, val storeUrl: String, val messageAr: String, val messageEn: String)
