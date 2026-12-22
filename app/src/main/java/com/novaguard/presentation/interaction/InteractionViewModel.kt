package com.novaguard.presentation.interaction

import androidx.lifecycle.ViewModel
import com.novaguard.domain.model.InteractionAvailability
import com.novaguard.domain.model.InteractionType
import com.novaguard.domain.repository.InteractionService

data class InteractionCapability(
    val type: InteractionType,
    val availability: InteractionAvailability
)

class InteractionViewModel(service: InteractionService) : ViewModel() {
    val capabilities: List<InteractionCapability> =
        InteractionType.entries.map { InteractionCapability(it, service.availability(it)) }
}
