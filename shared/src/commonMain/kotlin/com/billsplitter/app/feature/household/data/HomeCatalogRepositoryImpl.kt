/**
 * HomeCatalogRepositoryImpl — loads home_catalog.json from the app's resources once.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.data

import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.repository.HomeCatalogRepository
import com.billsplitter.app.generated.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class HomeCatalogRepositoryImpl : HomeCatalogRepository {
    private val lock = Mutex()
    private var loaded: HomeCatalog? = null

    override suspend fun catalog(): HomeCatalog = loaded ?: lock.withLock {
        loaded ?: withContext(Dispatchers.Default) { parseHomeCatalog(Res.readBytes("files/home_catalog.json").decodeToString()) }.also { loaded = it }
    }
}
