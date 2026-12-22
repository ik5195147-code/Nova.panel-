package com.novaguard.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.novaguard.domain.model.NotificationItem
import com.novaguard.domain.repository.NotificationRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Stores the notification history locally. The list stays empty until real events are recorded. */
class DataStoreNotificationRepository(
    private val dataStore: DataStore<Preferences>
) : NotificationRepository {

    private val key = stringPreferencesKey("notification_history_v1")

    override val notifications: Flow<List<NotificationItem>> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            val json = prefs[key]
            val items = if (json == null) emptyList() else NotificationsJsonCodec.decode(json)
            items.sortedByDescending { it.timestampMillis }
        }

    override suspend fun add(item: NotificationItem) =
        edit { current -> (listOf(item) + current).take(MAX_ITEMS) }

    override suspend fun markRead(id: String) =
        edit { current -> current.map { if (it.id == id) it.copy(isRead = true) else it } }

    override suspend fun markAllRead() =
        edit { current -> current.map { it.copy(isRead = true) } }

    override suspend fun clear() = edit { emptyList() }

    private suspend fun edit(transform: (List<NotificationItem>) -> List<NotificationItem>) {
        dataStore.edit { prefs ->
            val json = prefs[key]
            val current = if (json == null) emptyList() else NotificationsJsonCodec.decode(json)
            prefs[key] = NotificationsJsonCodec.encode(transform(current))
        }
    }

    private companion object {
        const val MAX_ITEMS = 200
    }
}
