package com.novaguard.presentation.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novaguard.domain.model.PairingFailure
import com.novaguard.domain.model.PairingResult
import com.novaguard.domain.model.PairingSession
import com.novaguard.domain.repository.PairingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PairingState {
    data object Idle : PairingState
    data class SessionReady(val session: PairingSession) : PairingState
    data class WaitingForChild(val session: PairingSession) : PairingState
    data class Success(val deviceName: String) : PairingState
    data class Failed(
        val session: PairingSession?,
        val failure: PairingFailure,
        val message: String
    ) : PairingState
}

data class PairingUiState(
    val state: PairingState = PairingState.Idle,
    val remainingSeconds: Long = 0L
)

class PairingViewModel(private val repository: PairingRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(PairingUiState())
    val uiState: StateFlow<PairingUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null
    private var pairingJob: Job? = null

    init {
        generateNewSession()
    }

    fun generateNewSession() {
        pairingJob?.cancel()
        countdownJob?.cancel()
        val session = repository.createSession()
        _uiState.value = PairingUiState(
            state = PairingState.SessionReady(session),
            remainingSeconds = session.remainingSeconds(System.currentTimeMillis())
        )
        countdownJob = viewModelScope.launch {
            while (true) {
                val remaining = session.remainingSeconds(System.currentTimeMillis())
                _uiState.update { it.copy(remainingSeconds = remaining) }
                if (remaining <= 0L) {
                    onSessionExpired(session)
                    break
                }
                delay(1_000L)
            }
        }
    }

    fun startPairing() {
        val session = when (val current = _uiState.value.state) {
            is PairingState.SessionReady -> current.session
            is PairingState.Failed ->
                if (current.failure == PairingFailure.EXPIRED) null else current.session
            else -> null
        } ?: return
        if (session.remainingSeconds(System.currentTimeMillis()) <= 0L) return

        pairingJob?.cancel()
        _uiState.update { it.copy(state = PairingState.WaitingForChild(session)) }
        pairingJob = viewModelScope.launch {
            val result: PairingResult = try {
                repository.awaitChildConfirmation(session)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PairingResult.Failed(
                    PairingFailure.UNKNOWN,
                    e.message ?: "An unexpected error occurred while pairing."
                )
            }
            when (result) {
                is PairingResult.Paired -> {
                    countdownJob?.cancel()
                    _uiState.update { it.copy(state = PairingState.Success(result.deviceName)) }
                }
                is PairingResult.Failed -> {
                    _uiState.update {
                        it.copy(state = PairingState.Failed(session, result.failure, result.message))
                    }
                }
            }
        }
    }

    private fun onSessionExpired(session: PairingSession) {
        val current = _uiState.value.state
        if (current is PairingState.SessionReady || current is PairingState.WaitingForChild) {
            pairingJob?.cancel()
            _uiState.update {
                it.copy(
                    state = PairingState.Failed(
                        session,
                        PairingFailure.EXPIRED,
                        "This pairing code has expired. Generate a new one to continue."
                    )
                )
            }
        }
    }
}
