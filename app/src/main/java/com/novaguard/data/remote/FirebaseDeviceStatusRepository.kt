package com.novaguard.data.remote

import com.novaguard.domain.model.ChargingState
import com.novaguard.domain.model.ChildDeviceInfo
import com.novaguard.domain.model.ChildDeviceState
import com.novaguard.domain.model.EXPECTED_CHILD_DEVICE_NAME
import com.novaguard.domain.repository.DeviceStatusRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

/**
 * Live status of the paired child phone. Online means the child reported within the last
 * [ONLINE_WINDOW_MILLIS]; otherwise the last known values are shown as Disconnected.
 */
class FirebaseDeviceStatusRepository(
    private val support: FirebaseSupport,
    private val linkStore: ParentLinkStore,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : DeviceStatusRepository {

    private data class DeviceDoc(
        val deviceName: String?,
        val batteryPercent: Int?,
        val charging: ChargingState,
        val wifiName: String?,
        val lastSyncMillis: Long?
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeChildDevice(): Flow<ChildDeviceState> =
        linkStore.link.flatMapLatest { link ->
            if (link == null) {
                flowOf<ChildDeviceState>(ChildDeviceState.NotPaired(EXPECTED_CHILD_DEVICE_NAME))
            } else {
                observeLinked(link)
            }
        }

    private fun observeLinked(link: ParentLink): Flow<ChildDeviceState> = flow {
        emit(ChildDeviceState.Loading)
        support.ensureSignedIn()
        val docs = callbackFlow<DeviceDoc?> {
            val registration = support.db.collection(Protocol.LINKS).document(link.sessionId)
                .collection(Protocol.STATE).document(Protocol.DOC_DEVICE)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    if (snap == null || !snap.exists()) {
                        trySend(null)
                    } else {
                        val battery = snap.getLong("batteryPercent")?.toInt()
                        trySend(
                            DeviceDoc(
                                deviceName = snap.getString("deviceName"),
                                batteryPercent = battery?.takeIf { it in 0..100 },
                                charging = when (snap.getString("charging")) {
                                    "CHARGING" -> ChargingState.CHARGING
                                    "NOT_CHARGING" -> ChargingState.NOT_CHARGING
                                    else -> ChargingState.UNKNOWN
                                },
                                wifiName = snap.getString("wifiName"),
                                lastSyncMillis = snap.getLong("lastSyncMillis")
                            )
                        )
                    }
                }
            awaitClose { registration.remove() }
        }
        // Re-evaluate every 30 seconds so "online" turns into "disconnected" even without new data.
        val ticker = flow {
            while (true) {
                emit(clock())
                delay(TICK_MILLIS)
            }
        }
        emitAll(combine(docs, ticker) { doc, now -> toState(link, doc, now) })
    }

    private fun toState(link: ParentLink, doc: DeviceDoc?, now: Long): ChildDeviceState {
        val info = ChildDeviceInfo(
            deviceName = doc?.deviceName ?: link.childName.ifBlank { EXPECTED_CHILD_DEVICE_NAME },
            batteryPercent = doc?.batteryPercent,
            chargingState = doc?.charging ?: ChargingState.UNKNOWN,
            wifiName = doc?.wifiName,
            lastSyncEpochMillis = doc?.lastSyncMillis
        )
        val last = doc?.lastSyncMillis
        val online = last != null && now - last <= ONLINE_WINDOW_MILLIS
        return if (online) ChildDeviceState.Connected(info) else ChildDeviceState.Disconnected(info)
    }

    private companion object {
        const val ONLINE_WINDOW_MILLIS = 90 * 1000L
        const val TICK_MILLIS = 15_000L
    }
}
