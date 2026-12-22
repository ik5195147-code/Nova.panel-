package com.novaguard.data.remote

import android.util.Base64
import com.novaguard.domain.model.InstalledAppInfo
import com.novaguard.domain.repository.AppsCatalogRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class FirebaseAppsCatalogRepository(
    private val support: FirebaseSupport,
    private val linkStore: ParentLinkStore
) : AppsCatalogRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeApps(): Flow<List<InstalledAppInfo>> =
        linkStore.link.flatMapLatest { link ->
            if (link == null) {
                flowOf(emptyList())
            } else {
                callbackFlow {
                    val registration = support.db.collection(Protocol.LINKS).document(link.sessionId)
                        .collection(Protocol.APPS)
                        .addSnapshotListener { snap, error ->
                            if (error != null) {
                                trySend(emptyList())
                                return@addSnapshotListener
                            }
                            val apps = snap?.documents.orEmpty().mapNotNull { doc ->
                                val label = doc.getString("label") ?: return@mapNotNull null
                                val iconPng = doc.getString("icon")?.let { decode(it) }
                                InstalledAppInfo(doc.id, label, iconPng)
                            }.sortedBy { it.label.lowercase() }
                            trySend(apps)
                        }
                    awaitClose { registration.remove() }
                }
            }
        }

    private fun decode(base64: String): ByteArray? =
        try {
            Base64.decode(base64, Base64.NO_WRAP)
        } catch (e: IllegalArgumentException) {
            null
        }
}
