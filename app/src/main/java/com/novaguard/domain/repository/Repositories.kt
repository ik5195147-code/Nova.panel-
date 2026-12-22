package com.novaguard.domain.repository

import com.novaguard.domain.model.AppLimitSettings
import com.novaguard.domain.model.ChildDeviceState
import com.novaguard.domain.model.InteractionAvailability
import com.novaguard.domain.model.InteractionType
import com.novaguard.domain.model.NotificationItem
import com.novaguard.domain.model.PairingResult
import com.novaguard.domain.model.PairingSession
import com.novaguard.domain.model.SyncResult
import kotlinx.coroutines.flow.Flow

/** Source of truth for the child device status. A Firebase implementation will replace the stub later. */
interface DeviceStatusRepository {
    fun observeChildDevice(): Flow<ChildDeviceState>
}

interface PairingRepository {
    /** Creates a new local pairing session (code + QR payload). */
    fun createSession(): PairingSession

    /** Suspends until the child device confirms the pairing, or fails. */
    suspend fun awaitChildConfirmation(session: PairingSession): PairingResult
}

/** Local persistence of the App Limits configuration. */
interface AppLimitsRepository {
    val settings: Flow<AppLimitSettings>
    suspend fun update(transform: (AppLimitSettings) -> AppLimitSettings)
}

/** Pushes the saved configuration to the child application (not available in v1.0). */
interface AppLimitsSyncService {
    suspend fun pushSettings(settings: AppLimitSettings): SyncResult
}

interface NotificationRepository {
    val notifications: Flow<List<NotificationItem>>
    suspend fun add(item: NotificationItem)
    suspend fun markRead(id: String)
    suspend fun markAllRead()
    suspend fun clear()
}

/** Consent-based interaction sessions (camera, screen, voice). Not available in v1.0. */
interface InteractionService {
    fun availability(type: InteractionType): InteractionAvailability
}
