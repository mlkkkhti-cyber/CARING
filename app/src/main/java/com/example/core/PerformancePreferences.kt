package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.CaringAppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class DetectorMethod(
    val id: String,
    val title: String,
    val subtitle: String
) {
    CROP_ENSEMBLE_38(
        id = "crop_ensemble_38",
        title = "Dual-Stage Crop + Gemini 3.8 Flash",
        subtitle = "Fast scout locates box first, then full-res crop zooms into Gemini 3.8 Flash."
    ),
    SINGLE_SHOT_HYDROGEN(
        id = "single_shot_hydrogen",
        title = "Single-Pass Gemini 4 Hydrogen",
        subtitle = "Classic full-scene pass with conditional zoom refinement."
    ),
    TURBO_LITE_35(
        id = "turbo_lite_35",
        title = "Turbo Gemini 3.5 Flash-Lite",
        subtitle = "Lowest-latency detector for quick spot checks on mobile data."
    );

    companion object {
        fun fromId(raw: String?): DetectorMethod {
            return entries.firstOrNull { it.id == raw } ?: CROP_ENSEMBLE_38
        }
    }
}

private val Context.caringPrefsDataStore by preferencesDataStore(name = "caring_performance_prefs")

class PerformancePreferences(private val context: Context) {

    private object Keys {
        val LOW_END_MODE = booleanPreferencesKey("low_end_mode")
        val DETECTOR_METHOD = stringPreferencesKey("detector_method")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val APP_THEME = stringPreferencesKey("app_theme")
        val CARD_HOLDER = stringPreferencesKey("card_holder")
    }

    val lowEndModeFlow: Flow<Boolean> = context.caringPrefsDataStore.data.map { prefs ->
        prefs[Keys.LOW_END_MODE] ?: false
    }

    val detectorMethodFlow: Flow<DetectorMethod> = context.caringPrefsDataStore.data.map { prefs ->
        DetectorMethod.fromId(prefs[Keys.DETECTOR_METHOD])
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

    suspend fun setDetectorMethod(method: DetectorMethod) {
        context.caringPrefsDataStore.edit { prefs ->
            prefs[Keys.DETECTOR_METHOD] = method.id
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
