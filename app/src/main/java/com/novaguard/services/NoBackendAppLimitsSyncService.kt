package com.novaguard.services

import com.novaguard.domain.model.AppLimitSettings
import com.novaguard.domain.model.SyncResult
import com.novaguard.domain.repository.AppLimitsSyncService

/** Placeholder for the future channel to the Child Application. It never claims a delivery. */
class NoBackendAppLimitsSyncService : AppLimitsSyncService {
    override suspend fun pushSettings(settings: AppLimitSettings): SyncResult =
        SyncResult.Unavailable(
            "No child device is connected. Your settings are saved on this phone only and are " +
                "not being enforced."
        )
}
