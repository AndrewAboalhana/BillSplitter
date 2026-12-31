/**
 * CheckForUpdateUseCaseTest — required / optional / none, and that failures or unknown builds never block.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.update

import com.billsplitter.app.core.app.AppInfo
import com.billsplitter.app.feature.update.domain.model.AppConfig
import com.billsplitter.app.feature.update.domain.model.UpdateRequirement
import com.billsplitter.app.feature.update.domain.repository.UpdateRepository
import com.billsplitter.app.feature.update.domain.usecase.CheckForUpdateUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CheckForUpdateUseCaseTest {
    private fun repo(r: Result<AppConfig?>) = object : UpdateRepository {
        override suspend fun config(platform: String) = r
        override val current = kotlinx.coroutines.flow.MutableStateFlow<AppConfig?>(null)
    }
    private val cfg = AppConfig(minVersion = 5, latestVersion = 8, storeUrl = "s", messageAr = "", messageEn = "")

    @Test fun belowMinIsRequired() = runTest {
        assertTrue(CheckForUpdateUseCase(repo(Result.success(cfg)), AppInfo("android", 4))() is UpdateRequirement.Required)
    }
    @Test fun belowLatestIsOptional() = runTest {
        assertTrue(CheckForUpdateUseCase(repo(Result.success(cfg)), AppInfo("android", 6))() is UpdateRequirement.Optional)
    }
    @Test fun latestIsNone() = runTest {
        assertEquals(UpdateRequirement.None, CheckForUpdateUseCase(repo(Result.success(cfg)), AppInfo("android", 8))())
    }
    @Test fun failureNeverBlocks() = runTest {
        assertEquals(UpdateRequirement.None, CheckForUpdateUseCase(repo(Result.failure(Exception("x"))), AppInfo("android", 1))())
    }
    @Test fun unknownPlatformNeverBlocks() = runTest {
        assertEquals(UpdateRequirement.None, CheckForUpdateUseCase(repo(Result.success(cfg)), AppInfo())())
    }

    @Test fun labelDisappearsAfterItsLastDay() {
        val c = AppConfig(1, 1, "", "", "", labels = mapOf("a" to com.billsplitter.app.feature.update.domain.model.FeatureLabel(com.billsplitter.app.feature.update.domain.model.FeatureLabelKind.New, "2027-01-31"), "b" to com.billsplitter.app.feature.update.domain.model.FeatureLabel(com.billsplitter.app.feature.update.domain.model.FeatureLabelKind.Beta)))
        assertEquals(com.billsplitter.app.feature.update.domain.model.FeatureLabelKind.New, c.label("a", "2027-01-31"))
        assertEquals(null, c.label("a", "2027-02-01"))
        assertEquals(com.billsplitter.app.feature.update.domain.model.FeatureLabelKind.Beta, c.label("b", "2030-01-01"))
        assertEquals(null, c.label("c", "2026-12-31"))
    }
}
