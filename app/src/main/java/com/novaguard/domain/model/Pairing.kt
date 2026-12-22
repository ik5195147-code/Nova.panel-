package com.novaguard.domain.model

data class PairingSession(
    val sessionId: String,
    val code: String,
    val qrPayload: String,
    val createdAtMillis: Long,
    val expiresAtMillis: Long
) {
    fun remainingSeconds(nowMillis: Long): Long =
        ((expiresAtMillis - nowMillis) / 1000L).coerceAtLeast(0L)
}

enum class PairingFailure {
    BACKEND_NOT_CONFIGURED,
    EXPIRED,
    REJECTED_BY_CHILD,
    NETWORK,
    UNKNOWN
}

sealed interface PairingResult {
    data class Paired(val deviceName: String) : PairingResult
    data class Failed(val failure: PairingFailure, val message: String) : PairingResult
}
