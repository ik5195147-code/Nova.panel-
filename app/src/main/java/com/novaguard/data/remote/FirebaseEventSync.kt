package com.novaguard.data.remote

import com.google.firebase.firestore.DocumentChange
import com.novaguard.domain.model.NotificationItem
import com.novaguard.domain.model.NotificationType
import com.novaguard.domain.repository.NotificationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch

/**
 * Copies the events the child app reports (warnings, limits reached, low battery, extension
 * requests) into this app's notification history. Runs while this app's process is alive.
 */
class FirebaseEventSync(
    private val support: FirebaseSupport,
    private val linkStore: ParentLinkStore,
    private val notifications: NotificationRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun start() {
        scope.launch {
            linkStore.link
                .flatMapLatest { link -> if (link == null) emptyFlow<NotificationItem>() else events(link.sessionId) }
                .retryWhen { _, _ ->
                    delay(RETRY_MILLIS)
                    true
                }
                .collect { item ->
                    if (linkStore.markImported(item.id)) notifications.add(item)
                }
        }
    }

    private fun events(sessionId: String): Flow<NotificationItem> = flow {
        support.ensureSignedIn()
        emitAll(
            callbackFlow<NotificationItem> {
                val registration = support.db.collection(Protocol.LINKS).document(sessionId)
                    .collection(Protocol.EVENTS)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }
                        snap?.documentChanges
                            ?.filter { it.type == DocumentChange.Type.ADDED }
                            ?.sortedBy { it.document.getLong("timestampMillis") ?: 0L }
                            ?.forEach { change ->
                                val doc = change.document
                                trySend(
                                    NotificationItem(
                                        id = doc.id,
                                        type = parseType(doc.getString("type")),
                                        title = doc.getString("title") ?: "Child device",
                                        message = doc.getString("message") ?: "",
                                        timestampMillis = doc.getLong("timestampMillis") ?: System.currentTimeMillis(),
                                        isRead = false
                                    )
                                )
                            }
                    }
                awaitClose { registration.remove() }
            }
        )
    }

    private fun parseType(raw: String?): NotificationType =
        try {
            NotificationType.valueOf(raw ?: "")
        } catch (e: IllegalArgumentException) {
            NotificationType.SYNC_ERROR
        }

    private companion object {
        const val RETRY_MILLIS = 10_000L
    }
}
