package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val HARNESS_META_PREFS = "caring_appcheck_meta"
private const val HARNESS_TOKEN_VERIFIED_KEY = "harness_debug_token_verified"

/**
 * Install the correct App Check provider before any Firebase Auth/Firestore/AI use.
 * Debug builds use the Firebase debug provider; signed/release builds use Play Integrity.
 * Never ship the debug provider as a release fallback.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val appCheck = FirebaseAppCheck.getInstance()
        appCheck.setTokenAutoRefreshEnabled(true)

        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val debugPrefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val metaPrefs = context.getSharedPreferences(HARNESS_META_PREFS, Context.MODE_PRIVATE)
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim().orEmpty()

            if (debugToken.isNotBlank()) {
                debugPrefs.edit().putString(DEBUG_SECRET_KEY, debugToken).commit()
                metaPrefs.edit().putBoolean(HARNESS_TOKEN_VERIFIED_KEY, true).commit()
                Log.d(TAG, "Debug App Check token received and persisted.")
            }

            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "Debug App Check provider installed. Register the generated debug token in Firebase Console.")
        } else {
            appCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
            Log.i(TAG, "Play Integrity App Check provider installed for release.")
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check before Firebase use.", e)
    }
}
