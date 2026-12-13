package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.caringPrefsDataStore by preferencesDataStore(name = "caring_performance_prefs")

class PerformancePreferences(private val context: Context) {

    private object Keys {
        val LOW_END_MODE = booleanPreferencesKey("low_end_mode")
    }

    val lowEndModeFlow: Flow<Boolean> = context.caringPrefsDataStore.data.map { prefs ->
        prefs[Keys.LOW_END_MODE] ?: false
    }

    suspend fun setLowEndMode(enabled: Boolean) {
        context.caringPrefsDataStore.edit { prefs ->
            prefs[Keys.LOW_END_MODE] = enabled
        }
    }
}
