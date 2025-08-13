package com.example.notediary.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.notediary.R
import com.example.notediary.MainActivity
import com.example.notediary.data.Note

class NotificationService {
    
    companion object {
        private const val CHANNEL_ID = "reminder_notifications"
        private const val CHANNEL_NAME = "Note Reminders"
        private const val CHANNEL_DESCRIPTION = "Notifications for note reminders"
        private const val TAG = "NotificationService"
        
        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val importance = NotificationManager.IMPORTANCE_HIGH
                val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                    description = CHANNEL_DESCRIPTION
                    enableVibration(true)
                    enableLights(true)
                    setShowBadge(true)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }

                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.createNotificationChannel(channel)
                Log.d(TAG, "Notification channel created: $CHANNEL_ID")
            }
        }
        
        fun showReminderNotification(context: Context, note: Note) {
            Log.d(TAG, "Attempting to show notification for note: ${note.title}")

            // Create notification channel if needed
            createNotificationChannel(context)

            // Check if notifications are enabled
            val notificationManager = NotificationManagerCompat.from(context)
            if (!notificationManager.areNotificationsEnabled()) {
                Log.w(TAG, "Notifications are disabled by user")
                return
            }

            // Create intent to open the app when notification is tapped
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra("note_id", note.id)
                putExtra("open_note", true)
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                note.id.toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Build the notification with more robust settings
            val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("📝 Note Reminder")
                .setContentText(note.title.ifEmpty { "Untitled Note" })
                .setStyle(NotificationCompat.BigTextStyle()
                    .bigText(buildNotificationText(note)))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)

            // For Android 8.0+ ensure channel importance
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val systemNotificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = systemNotificationManager.getNotificationChannel(CHANNEL_ID)
                if (channel?.importance == NotificationManager.IMPORTANCE_NONE) {
                    Log.w(TAG, "Notification channel is disabled")
                    return
                }
            }

            val notification = notificationBuilder.build()

            // Show the notification
            try {
                val notificationId = note.id.toInt()
                notificationManager.notify(notificationId, notification)
                Log.d(TAG, "Notification shown successfully with ID: $notificationId")
            } catch (e: SecurityException) {
                Log.e(TAG, "SecurityException: Notification permission not granted", e)
            } catch (e: Exception) {
                Log.e(TAG, "Error showing notification", e)
            }
        }
        
        private fun buildNotificationText(note: Note): String {
            val title = note.title.ifEmpty { "Untitled Note" }
            val content = if (note.content.isNotEmpty()) {
                if (note.content.length > 100) {
                    note.content.take(100) + "..."
                } else {
                    note.content
                }
            } else {
                "No content"
            }
            
            return "$title\n\n$content"
        }
        
        fun cancelNotification(context: Context, noteId: Long) {
            NotificationManagerCompat.from(context).cancel(noteId.toInt())
        }
    }
}
