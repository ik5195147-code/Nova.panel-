package com.novaguard.data.remote

import com.novaguard.domain.model.InstalledAppInfo
import com.novaguard.domain.repository.AppsCatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Used when no server is configured: honestly reports no apps rather than inventing any. */
class NoBackendAppsCatalogRepository : AppsCatalogRepository {
    override fun observeApps(): Flow<List<InstalledAppInfo>> = flowOf(emptyList())
}
