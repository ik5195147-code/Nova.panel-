package com.novaguard.data.remote

import com.novaguard.domain.model.PairingFailure
import com.novaguard.domain.model.PairingResult
import com.novaguard.domain.model.PairingSession
import com.novaguard.domain.repository.PairingRepository
import com.novaguard.domain.usecase.PairingCodeGenerator

/**
 * v1.0 pairing repository. The code and QR payload are generated locally and securely, but no
 * server knows about them, so waiting for a child device always fails with
 * [PairingFailure.BACKEND_NOT_CONFIGURED]. A success is never simulated.
 */
class NoBackendPairingRepository(
    private val generator: PairingCodeGenerator = PairingCodeGenerator(),
    private val sessionLifetimeMillis: Long = 10 * 60 * 1000L,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : PairingRepository {

    override fun createSession(): PairingSession {
        val now = clock()
        val sessionId = generator.newSessionId()
        val code = generator.newCode()
        return PairingSession(
            sessionId = sessionId,
            code = code,
            qrPayload = generator.buildQrPayload(sessionId, code),
            createdAtMillis = now,
            expiresAtMillis = now + sessionLifetimeMillis
        )
    }

    override suspend fun awaitChildConfirmation(session: PairingSession): PairingResult =
        PairingResult.Failed(
            failure = PairingFailure.BACKEND_NOT_CONFIGURED,
            message = "No pairing backend is configured yet, so a child device cannot connect. " +
                "This will work once Firebase and the Child Application are integrated."
        )
}
