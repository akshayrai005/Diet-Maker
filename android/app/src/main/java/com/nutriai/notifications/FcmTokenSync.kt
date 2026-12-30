package com.nutriai.notifications

import android.content.Context
import com.google.firebase.messaging.FirebaseMessaging
import com.nutriai.data.AppRepository
import kotlinx.coroutines.tasks.await

/**
 * Syncs the FCM device token to the server.
 * Call after login and on app startup when logged in.
 * Uses shared prefs to avoid re-registering on every launch.
 */
object FcmTokenSync {

    suspend fun syncIfNeeded(context: Context, repository: AppRepository) {
        try {
            val prefs = context.getSharedPreferences("fcm", Context.MODE_PRIVATE)
            val synced = prefs.getBoolean("token_synced", false)
            val token = prefs.getString("token", null)
                ?: FirebaseMessaging.getInstance().token.await()

            // Save token locally
            prefs.edit().putString("token", token).apply()

            if (!synced || !prefs.getBoolean("token_synced", false)) {
                repository.registerFcmToken(token).fold(
                    onSuccess = {
                        prefs.edit().putBoolean("token_synced", true).apply()
                    },
                    onFailure = { /* will retry next app open */ },
                )
            }
        } catch (_: Exception) {
            // Firebase not configured yet — will work once google-services.json is added
        }
    }

    suspend fun unregister(context: Context, repository: AppRepository) {
        try {
            val prefs = context.getSharedPreferences("fcm", Context.MODE_PRIVATE)
            val token = prefs.getString("token", null) ?: return
            repository.unregisterFcmToken(token)
            prefs.edit().putBoolean("token_synced", false).apply()
        } catch (_: Exception) { }
    }
}
