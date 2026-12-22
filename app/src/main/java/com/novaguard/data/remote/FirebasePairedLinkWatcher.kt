package com.novaguard.data.remote

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch

/**
 * Keeps this phone's link to the child in sync with Firestore, independent of any screen.
 *
 * The child confirms a pairing by marking the pairing as "paired". This watcher notices that
 * for every pairing this phone created, even if the Connect Child screen was closed, "Start
 * pairing" was never tapped, or the app was restarted afterwards. The newest paired child wins.
 */
class FirebasePairedLinkWatcher(
    private val support: FirebaseSupport,
    private val linkStore: ParentLinkStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun start() {
        scope.launch {
            callbackFlow<ParentLink?> {
                val uid = support.ensureSignedIn()
                val registration = support.db.collection(Protocol.PAIRINGS)
                    .whereEqualTo("parentUid", uid)
                    .whereEqualTo("status", Protocol.STATUS_PAIRED)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }
                        val newest = snap?.documents?.maxByOrNull { it.getLong("pairedAt") ?: 0L }
                        trySend(
                            newest?.let { ParentLink(it.id, it.getString("childName") ?: "") }
                        )
                    }
                awaitClose { registration.remove() }
            }
                .retryWhen { _, _ ->
                    delay(RETRY_MILLIS)
                    true
                }
                .collect { link ->
                    if (link != null && linkStore.link.value?.sessionId != link.sessionId) {
                        linkStore.save(link)
                    }
                }
        }
    }

    private companion object {
        const val RETRY_MILLIS = 10_000L
    }
}
