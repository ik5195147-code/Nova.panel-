package com.novaguard.domain.model

/**
 * Future, consent-based interaction sessions. Every type requires explicit approval on the
 * child device, a visible indicator while active, and a stop control. None are implemented in v1.0.
 */
enum class InteractionType {
    CAMERA_SESSION,
    SCREEN_SHARING,
    SCREEN_RECORDING,
    VOICE_COMMUNICATION
}

sealed interface InteractionAvailability {
    data object Available : InteractionAvailability
    data class Unavailable(val reason: String) : InteractionAvailability
}
