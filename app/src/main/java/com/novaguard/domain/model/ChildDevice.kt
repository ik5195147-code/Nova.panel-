package com.novaguard.domain.model

/** Name of the child device this system is designed for. Used only as a label, never as live data. */
const val EXPECTED_CHILD_DEVICE_NAME = "Samsung Galaxy M01s"

enum class ChargingState { CHARGING, NOT_CHARGING, UNKNOWN }

/** Live information reported by a paired child device. Every field except the name may be unavailable. */
data class ChildDeviceInfo(
    val deviceName: String,
    val batteryPercent: Int?,
    val chargingState: ChargingState,
    val wifiName: String?,
    val lastSyncEpochMillis: Long?
)

sealed interface ChildDeviceState {
    /** Checking whether a child device is paired / reachable. */
    data object Loading : ChildDeviceState

    /** No child device has been paired with this parent device yet. */
    data class NotPaired(val expectedDeviceName: String) : ChildDeviceState

    /** A child device is paired but currently unreachable. [info] holds the last known values. */
    data class Disconnected(val info: ChildDeviceInfo) : ChildDeviceState

    /** A child device is paired and reporting. */
    data class Connected(val info: ChildDeviceInfo) : ChildDeviceState

    data class Error(val message: String) : ChildDeviceState
}
