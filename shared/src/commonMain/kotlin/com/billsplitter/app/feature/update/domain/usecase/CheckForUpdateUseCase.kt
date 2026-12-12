/**
 * CheckForUpdateUseCase
 *
 * versionCode < min_version → Required; < latest_version → Optional; otherwise / on any failure → None.
 * The message falls back to a default per language; the store URL falls back to the Play listing of this app.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.update.domain.usecase

import com.billsplitter.app.core.app.AppInfo
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.update.domain.model.UpdateRequirement
import com.billsplitter.app.feature.update.domain.repository.UpdateRepository

class CheckForUpdateUseCase(private val repo: UpdateRepository, private val app: AppInfo) {
    suspend operator fun invoke(): UpdateRequirement {
        if (app.platform != "android" && app.platform != "ios") return UpdateRequirement.None
        val c = repo.config(app.platform).getOrNull() ?: return UpdateRequirement.None
        val msg = tr(c.messageAr, c.messageEn)
        return when {
            app.versionCode < c.minVersion -> UpdateRequirement.Required(c.storeUrl, msg)
            app.versionCode < c.latestVersion -> UpdateRequirement.Optional(c.storeUrl, msg)
            else -> UpdateRequirement.None
        }
    }
}
