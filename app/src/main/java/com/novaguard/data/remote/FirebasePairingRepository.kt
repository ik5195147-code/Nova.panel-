package com.novaguard.data.remote

import com.google.firebase.firestore.DocumentReference
import com.novaguard.domain.model.PairingFailure
import com.novaguard.domain.model.PairingResult
import com.novaguard.domain.model.PairingSession
import com.novaguard.domain.repository.PairingRepository
import com.novaguard.domain.usecase.PairingCodeGenerator
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Real pairing: publishes the session (code + expiry) to Firestore and waits until the child app
 * claims it. A success is only reported when the child really confirmed on its phone.
 */
class FirebasePairingRepository(
    private val support: FirebaseSupport,
    private val linkStore: ParentLinkStore,
    private val generator: PairingCodeGenerator = PairingCodeGenerator(),
    private val sessionLifetimeMillis: Long = 10 * 60 * 1000L,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : PairingRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val registrations = ConcurrentHashMap<String, Deferred<Result<Unit>>>()
    private val lastPublishErrors = ConcurrentHashMap<String, Throwable>()

    override fun createSession(): PairingSession {
        val now = clock()
        val sessionId = generator.newSessionId()
        val code = generator.newCode()
        val session = PairingSession(
            sessionId = sessionId,
            code = code,
            qrPayload = generator.buildQrPayload(sessionId, code),
            createdAtMillis = now,
            expiresAtMillis = now + sessionLifetimeMillis
        )
        if (support.isConfigured) register(session)
        return session
    }

    private fun register(session: PairingSession): Deferred<Result<Unit>> {
        val job = scope.async { publishWithRetry(session) }
        registrations[session.sessionId] = job
        return job
    }

    /**
     * Publishes the session and keeps retrying every few seconds until it works or the code
     * expires, so a temporary problem (no internet, sign-in not ready, rules just published)
     * fixes itself without generating a new code.
     */
    private suspend fun publishWithRetry(session: PairingSession): Result<Unit> {
        while (clock() < session.expiresAtMillis) {
            try {
                publish(session)
                lastPublishErrors.remove(session.sessionId)
                return Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastPublishErrors[session.sessionId] = e
            }
            delay(RETRY_MILLIS)
        }
        return Result.failure(lastPublishErrors[session.sessionId] ?: IllegalStateException("Code expired"))
    }

    private suspend fun publish(session: PairingSession) {
        val uid = support.ensureSignedIn()
        support.db.collection(Protocol.PAIRINGS).document(session.sessionId).set(
            mapOf(
                "parentUid" to uid,
                "code" to session.code.replace("-", ""),
                "status" to Protocol.STATUS_WAITING,
                "createdAt" to session.createdAtMillis,
                "expiresAt" to session.expiresAtMillis
            )
        ).await()
    }

    override suspend fun awaitChildConfirmation(session: PairingSession): PairingResult {
        if (!support.isConfigured) {
            return PairingResult.Failed(PairingFailure.BACKEND_NOT_CONFIGURED, FirebaseSupport.NOT_CONFIGURED_MESSAGE)
        }
        return try {
            val registration = registrations[session.sessionId] ?: register(session)
            val published = withTimeoutOrNull(PUBLISH_TIMEOUT_MS) { registration.await() }
            if (published == null) {
                // Still retrying in the background. Say what is wrong, if we know.
                val error = lastPublishErrors[session.sessionId]
                if (error != null) {
                    val (failure, message) = support.describe(error)
                    return PairingResult.Failed(failure, message)
                }
                return PairingResult.Failed(
                    PairingFailure.NETWORK,
                    "Could not reach the server. Check the internet connection and try again."
                )
            }
            published.exceptionOrNull()?.let { error ->
                val (failure, message) = support.describe(error)
                return PairingResult.Failed(failure, message)
            }

            val remaining = session.expiresAtMillis - clock()
            if (remaining <= 0L) {
                return PairingResult.Failed(PairingFailure.EXPIRED, "This pairing code has expired. Generate a new one.")
            }
            val childName = withTimeoutOrNull(remaining) { awaitPaired(session.sessionId) }
                ?: return PairingResult.Failed(PairingFailure.EXPIRED, "This pairing code has expired. Generate a new one.")

            linkStore.save(ParentLink(session.sessionId, childName))
            registrations.remove(session.sessionId)
            lastPublishErrors.remove(session.sessionId)
            PairingResult.Paired(childName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val (failure, message) = support.describe(e)
            PairingResult.Failed(failure, message)
        }
    }

    private suspend fun awaitPaired(sessionId: String): String {
        val ref: DocumentReference = support.db.collection(Protocol.PAIRINGS).document(sessionId)
        return callbackFlow<String> {
            val registration = ref.addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snap != null && snap.getString("status") == Protocol.STATUS_PAIRED) {
                    trySend(snap.getString("childName") ?: "Child device")
                }
            }
            awaitClose { registration.remove() }
        }.first()
    }

    private companion object {
        const val PUBLISH_TIMEOUT_MS = 15_000L
        const val RETRY_MILLIS = 4_000L
    }
}
