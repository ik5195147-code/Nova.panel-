package com.novaguard.data.remote

import com.novaguard.domain.model.ChildDeviceState
import com.novaguard.domain.model.EXPECTED_CHILD_DEVICE_NAME
import com.novaguard.domain.repository.DeviceStatusRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * v1.0 implementation used while no backend exists. It never invents device data: after a brief
 * "checking" phase it reports that no child device is paired. Replace with a Firebase-backed
 * implementation of [DeviceStatusRepository] when pairing and sync are available.
 */
class NoBackendDeviceStatusRepository : DeviceStatusRepository {
    override fun observeChildDevice(): Flow<ChildDeviceState> = flow {
        emit(ChildDeviceState.Loading)
        delay(400)
        emit(ChildDeviceState.NotPaired(EXPECTED_CHILD_DEVICE_NAME))
    }
}
