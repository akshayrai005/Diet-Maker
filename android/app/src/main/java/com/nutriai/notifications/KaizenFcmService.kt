package com.nutriai.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.nutriai.R
import com.nutriai.MainActivity

/**
 * Handles incoming FCM push notifications from the server.
 * These survive OEM battery killers because FCM uses Google Play Services'
 * persistent connection — Xiaomi, Samsung, Oppo all whitelist GMS.
 */
class KaizenFcmService : FirebaseMessagingService() {

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Store locally — will be sent to server on next app open / login
        getSharedPreferences("fcm", Context.MODE_PRIVATE)
            .edit()
            .putString("token", token)
            .putBoolean("token_synced", false)
            .apply()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title ?: message.data["title"] ?: "Kaizen"
        val body = message.notification?.body ?: message.data["body"] ?: return
        val screen = message.data["screen"] ?: "home"

        showNotification(title, body, screen)
    }

    private fun showNotification(title: String, body: String, screen: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", screen)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, System.currentTimeMillis().toInt(), intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
        )

        val channelId = "kaizen_coach"
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channels = listOf(
                NotificationChannel("kaizen_coach", "Coach Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Meal, water, exercise reminders from your digital trainer"
                    enableVibration(true)
                },
                NotificationChannel("kaizen_meals", "Meal Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Breakfast, lunch, dinner, snack reminders"
                    enableVibration(true)
                },
                NotificationChannel("kaizen_water", "Water Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Hydration reminders"
                },
                NotificationChannel("kaizen_exercise", "Exercise Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Workout time reminders"
                    enableVibration(true)
                },
            )
            channels.forEach { manager.createNotificationChannel(it) }
        }
    }
}
