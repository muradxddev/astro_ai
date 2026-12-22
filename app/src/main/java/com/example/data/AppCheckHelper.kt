package com.example.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

/**
 * Installs App Check before Firebase AI Logic/Auth/Firestore calls.
 * The CI debug-token preference keys are Firebase SDK internals; re-check them
 * when upgrading the App Check SDK.
 */
fun configureAppCheck(context: Context) {
    try {
        val options = FirebaseOptions.fromResource(context)
        val persistenceKey = FirebaseApp.getPersistenceKey(
            FirebaseApp.DEFAULT_APP_NAME,
            options,
        )
        val debugToken = BuildConfig.APP_CHECK_DEBUG_TOKEN.trim()

        // Seed the registered CI debug token before creating the App Check provider.
        if (BuildConfig.DEBUG && debugToken.isNotEmpty()) {
            context.getSharedPreferences(
                DEBUG_STORE_PREFIX + persistenceKey,
                Context.MODE_PRIVATE,
            ).edit().putString(DEBUG_SECRET_KEY, debugToken).apply()
            Log.i(TAG, "CI App Check debug token configured.")
        }

        val app = FirebaseApp.getApps(context).firstOrNull()
            ?: FirebaseApp.initializeApp(context)
            ?: throw IllegalStateException("Firebase options missing; check google-services.json")

        val appCheck = FirebaseAppCheck.getInstance(app)
        if (BuildConfig.DEBUG) {
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.i(TAG, "Debug App Check provider installed.")
        } else {
            appCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
            Log.i(TAG, "Play Integrity App Check provider installed.")
        }
    } catch (e: Exception) {
        Log.e(TAG, "Firebase App Check initialization failed", e)
    }
}
