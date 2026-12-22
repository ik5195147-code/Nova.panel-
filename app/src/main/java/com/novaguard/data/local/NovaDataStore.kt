package com.novaguard.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/** Single Preferences DataStore for all local settings of the parent app. */
internal val Context.novaDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_guard")
