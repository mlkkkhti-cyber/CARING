package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.ui.theme.CaringAppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.caringPrefsDataStore by preferencesDataStore(name = "caring_performance_prefs")

class PerformancePreferences(private val context: Context) {

    private object Keys {
        val LOW_END_MODE = booleanPreferencesKey("low_end_mode")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val APP_THEME = stringPreferencesKey("app_theme")
        val CARD_HOLDER = stringPreferencesKey("card_holder")
    }

    val lowEndModeFlow: Flow<Boolean> = context.caringPrefsDataStore.data.map { prefs ->
        prefs[Keys.LOW_END_MODE] ?: BuildConfig.IS_LITE_EDITION
    }

    val githubRepoFlow: Flow<String> = context.caringPrefsDataStore.data.map { prefs ->
        prefs[Keys.GITHUB_REPO].orEmpty()
    }

    val appThemeFlow: Flow<CaringAppTheme> = context.caringPrefsDataStore.data.map { prefs ->
        CaringAppTheme.fromId(prefs[Keys.APP_THEME])
    }

    val cardHolderFlow: Flow<String> = context.caringPrefsDataStore.data.map { prefs ->
        prefs[Keys.CARD_HOLDER]?.takeIf { it.isNotBlank() } ?: "holder_sleeve"
    }

    suspend fun setLowEndMode(enabled: Boolean) {
        context.caringPrefsDataStore.edit { prefs ->
            prefs[Keys.LOW_END_MODE] = enabled
        }
    }

    suspend fun setGithubRepo(repoSlug: String) {
        context.caringPrefsDataStore.edit { prefs ->
            prefs[Keys.GITHUB_REPO] = repoSlug.trim()
        }
    }

    suspend fun setAppTheme(themeId: String) {
        context.caringPrefsDataStore.edit { prefs ->
            prefs[Keys.APP_THEME] = CaringAppTheme.fromId(themeId).id
        }
    }

    suspend fun setCardHolder(holderId: String) {
        context.caringPrefsDataStore.edit { prefs ->
            prefs[Keys.CARD_HOLDER] = holderId.trim().ifBlank { "holder_sleeve" }
        }
    }
}
