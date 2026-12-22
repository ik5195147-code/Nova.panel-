package com.novaguard.services

import com.novaguard.domain.model.InteractionAvailability
import com.novaguard.domain.model.InteractionType
import com.novaguard.domain.repository.InteractionService

/**
 * v1.0 stub. Future implementations must obtain explicit consent on the child device, show a
 * visible indicator for the whole session and provide a stop control. Nothing runs covertly.
 */
class NoBackendInteractionService : InteractionService {
    override fun availability(type: InteractionType): InteractionAvailability =
        InteractionAvailability.Unavailable(
            "Requires the Child Application and a backend. Not available in version 1.0."
        )
}
