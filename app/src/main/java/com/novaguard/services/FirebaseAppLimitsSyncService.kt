package com.novaguard.services

import com.novaguard.data.local.AppLimitsJsonCodec
import com.novaguard.data.remote.FirebaseSupport
import com.novaguard.data.remote.ParentLinkStore
import com.novaguard.data.remote.Protocol
import com.novaguard.domain.model.AppLimitSettings
import com.novaguard.domain.model.SyncResult
import com.novaguard.domain.repository.AppLimitsSyncService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Sends the App Limits to the paired child phone and waits for the child's confirmation.
 * "Success" is only returned after the child app really applied the settings.
 */
class FirebaseAppLimitsSyncService(
    private val support: FirebaseSupport,
    private val linkStore: ParentLinkStore
) : AppLimitsSyncService {

    override suspend fun pushSettings(settings: AppLimitSettings): SyncResult {
        if (!support.isConfigured) {
            return SyncResult.Unavailable(FirebaseSupport.NOT_CONFIGURED_MESSAGE)
        }
        val link = linkStore.link.value
            ?: return SyncResult.Unavailable(
                "No child device is connected. Your settings are saved on this phone and will not be " +
                    "enforced until a child is connected."
            )
        val updatedAt = System.currentTimeMillis()
        return try {
            support.ensureSignedIn()
            val root = support.db.collection(Protocol.LINKS).document(link.sessionId)
            val written = withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                root.collection(Protocol.CONFIG).document(Protocol.DOC_LIMITS).set(
                    mapOf("json" to AppLimitsJsonCodec.encode(settings), "updatedAt" to updatedAt)
                ).await()
                true
            }
            if (written == null) {
                return SyncResult.Unavailable(
                    "Could not reach the server. The settings are saved here and will be delivered " +
                        "when this phone is back online."
                )
            }
            val confirmed = withTimeoutOrNull(ACK_TIMEOUT_MS) {
                callbackFlow<Long> {
                    val registration = root.collection(Protocol.STATE).document(Protocol.DOC_LIMITS_ACK)
                        .addSnapshotListener { snap, error ->
                            if (error != null) {
                                close(error)
                                return@addSnapshotListener
                            }
                            val acked = snap?.getLong("updatedAt")
                            if (acked != null) trySend(acked)
                        }
                    awaitClose { registration.remove() }
                }.first { it >= updatedAt }
            }
            if (confirmed != null) {
                SyncResult.Success
            } else {
                SyncResult.Unavailable(
                    "Sent. The child phone did not answer yet (it may be offline). It will apply the " +
                        "limits the next time it connects."
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SyncResult.Failure(e.message ?: "Unknown error")
        }
    }

    private companion object {
        const val WRITE_TIMEOUT_MS = 10_000L
        const val ACK_TIMEOUT_MS = 12_000L
    }
}
