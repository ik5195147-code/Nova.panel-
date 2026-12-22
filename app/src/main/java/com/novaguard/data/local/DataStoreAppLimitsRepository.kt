package com.novaguard.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.novaguard.domain.model.AppLimitSettings
import com.novaguard.domain.repository.AppLimitsRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class DataStoreAppLimitsRepository(
    private val dataStore: DataStore<Preferences>
) : AppLimitsRepository {

    private val key = stringPreferencesKey("app_limit_settings_v1")

    override val settings: Flow<AppLimitSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            val json = prefs[key]
            if (json == null) AppLimitSettings() else AppLimitsJsonCodec.decode(json)
        }

    override suspend fun update(transform: (AppLimitSettings) -> AppLimitSettings) {
        dataStore.edit { prefs ->
            val json = prefs[key]
            val current = if (json == null) AppLimitSettings() else AppLimitsJsonCodec.decode(json)
            prefs[key] = AppLimitsJsonCodec.encode(transform(current))
        }
    }
}
