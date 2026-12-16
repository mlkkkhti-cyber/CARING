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

enum class DetectorMethod(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeLabel: String
) {
    ROBOFLOW_UNIVERSE(
        id = "roboflow_universe",
        title = "Roboflow Car Make & Model API",
        subtitle = "Identifies vehicle make & model via Roboflow Universe (strict 80% confidence threshold).",
        badgeLabel = "ROBOFLOW"
    ),
    CROP_ENSEMBLE_38(
        id = "crop_ensemble_38",
        title = "Dual-Stage Crop + Gemini 3.8 Flash",
        subtitle = "Fast scout locates box first, then full-res crop zooms into Gemini 3.8 Flash.",
        badgeLabel = "CROP 3.8"
    ),
    ML_KIT_HYBRID(
        id = "ml_kit_hybrid",
        title = "#1 ML Kit Box + Gemini Crop",
        subtitle = "On-device ML Kit detects vehicle bounds offline first, then sends tight high-res crops to Gemini.",
        badgeLabel = "ML KIT"
    ),
    BURST_FUSION(
        id = "burst_fusion",
        title = "#3 3-Frame Burst Consensus",
        subtitle = "Snaps 3 rapid frames, ranks sharpness locally, and fuses best views in Gemini vision.",
        badgeLabel = "BURST 3X"
    ),
    MULTI_CROP_BADGE(
        id = "multi_crop_badge",
        title = "#4 Badge, Grille & Trim Ensemble",
        subtitle = "Extracts full profile + front grille, rear badge & wheel caliper crops for exact trim reading.",
        badgeLabel = "MULTI-CROP"
    ),
    EXTERNAL_AUTO_VISION_API(
        id = "external_auto_vision_api",
        title = "#6 Dedicated Auto Vision API",
        subtitle = "Queries your CAR_VISION_API_URL endpoint (from AI Studio Secrets) with Gemini fallback if unset.",
        badgeLabel = "AUTO API"
    ),
    SINGLE_SHOT_HYDROGEN(
        id = "single_shot_hydrogen",
        title = "Single-Pass Gemini 4 Hydrogen",
        subtitle = "Classic full-scene pass with conditional zoom refinement.",
        badgeLabel = "HYDROGEN"
    ),
    TURBO_LITE_35(
        id = "turbo_lite_35",
        title = "Turbo Gemini 3.5 Flash-Lite",
        subtitle = "Lowest-latency detector for quick spot checks on mobile data.",
        badgeLabel = "LITE 3.5"
    );

    companion object {
        fun fromId(raw: String?): DetectorMethod {
            return entries.firstOrNull { it.id == raw } ?: ROBOFLOW_UNIVERSE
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
        prefs[Keys.LOW_END_MODE] ?: BuildConfig.IS_LITE_EDITION
    }

    val detectorMethodFlow: Flow<DetectorMethod> = context.caringPrefsDataStore.data.map { prefs ->
        val parsed = DetectorMethod.fromId(prefs[Keys.DETECTOR_METHOD])
        if (BuildConfig.IS_LITE_EDITION && parsed == DetectorMethod.ML_KIT_HYBRID) {
            DetectorMethod.ROBOFLOW_UNIVERSE
        } else {
            parsed
        }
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
