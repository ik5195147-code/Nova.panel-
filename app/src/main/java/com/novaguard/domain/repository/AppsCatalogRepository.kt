package com.novaguard.domain.repository

import com.novaguard.domain.model.InstalledAppInfo
import kotlinx.coroutines.flow.Flow

/** The apps installed on the paired child device, for picking what to limit by name and icon. */
interface AppsCatalogRepository {
    fun observeApps(): Flow<List<InstalledAppInfo>>
}
