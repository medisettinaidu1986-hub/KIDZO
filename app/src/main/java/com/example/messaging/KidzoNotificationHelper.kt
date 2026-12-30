package com.example.messaging

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object KidzoNotificationHelper {
    const val DROPPED_CHANNEL_ID = "kidzo_dropped_alerts"
    const val EXTRA_NOTIFICATION_TYPE = "notification_type"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureDroppedChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(DROPPED_CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            DROPPED_CHANNEL_ID,
            context.getString(R.string.notification_channel_dropped_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_dropped_desc)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun showDroppedNotification(
        context: Context,
        notificationId: String,
        title: String,
        fallbackBody: String,
        studentName: String,
        location: String,
        busName: String,
        droppedAtMillis: Long?,
        headline: String = "",
        type: String = "dropped",
    ) {
        if (!hasNotificationPermission(context)) return
        ensureDroppedChannel(context)

        val dateLabel = droppedAtMillis?.let { millis ->
            SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))
        }
        val timeLabel = droppedAtMillis?.let { millis ->
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))
        }
        val formattedBody = if (headline.isNotBlank()) {
            val details = buildList {
                if (dateLabel != null) add(dateLabel)
                if (timeLabel != null) add(timeLabel)
                if (location.isNotBlank()) add("Location: $location")
                if (busName.isNotBlank()) add(busName)
            }.joinToString(" • ")
            if (details.isNotEmpty()) "$headline ($details)" else headline
        } else if (studentName.isNotBlank() && location.isNotBlank()) {
            val busSuffix = if (busName.isNotBlank()) " ($busName)" else ""
            if (dateLabel != null && timeLabel != null) {
                "$studentName was dropped off at $location on $dateLabel at $timeLabel$busSuffix."
            } else if (timeLabel != null) {
                "$studentName was dropped off at $location at $timeLabel$busSuffix."
            } else {
                "$studentName was dropped off at $location$busSuffix."
            }
        } else {
            fallbackBody
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIFICATION_TYPE, type)
        }
        val requestCode = notificationId.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val defaultTitle = if (type == "picked_up") "Picked Up" else "Dropped"
        val notification = NotificationCompat.Builder(context, DROPPED_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_kidzo_bus)
            .setContentTitle(title.ifBlank { defaultTitle })
            .setContentText(formattedBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(formattedBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, requestCode, notification)
        }
    }

    fun tokenDocId(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.trim().toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
