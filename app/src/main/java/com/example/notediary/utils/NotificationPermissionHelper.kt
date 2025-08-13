package com.example.notediary.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

class NotificationPermissionHelper {
    
    companion object {
        private const val TAG = "NotificationPermission"
        const val NOTIFICATION_PERMISSION_REQUEST_CODE = 1001
        const val EXACT_ALARM_PERMISSION_REQUEST_CODE = 1002
        
        /**
         * Check if notification permission is granted
         */
        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        }
        
        /**
         * Request notification permission for Android 13+
         */
        fun requestNotificationPermission(activity: Activity) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (!hasNotificationPermission(activity)) {
                    Log.d(TAG, "Requesting notification permission")
                    ActivityCompat.requestPermissions(
                        activity,
                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                        NOTIFICATION_PERMISSION_REQUEST_CODE
                    )
                }
            }
        }
        
        /**
         * Show dialog to explain why notification permission is needed
         */
        fun showNotificationPermissionRationale(activity: Activity, onPositive: () -> Unit) {
            AlertDialog.Builder(activity)
                .setTitle("Notification Permission Required")
                .setMessage("This app needs notification permission to show you reminders for your notes. Please grant the permission to receive timely reminders.")
                .setPositiveButton("Grant Permission") { _, _ ->
                    onPositive()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        
        /**
         * Open app notification settings
         */
        fun openNotificationSettings(context: Context) {
            try {
                val intent = Intent().apply {
                    when {
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                            action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        }
                        else -> {
                            action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    }
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Error opening notification settings", e)
            }
        }
        
        /**
         * Check if exact alarm permission is granted (Android 12+)
         */
        fun hasExactAlarmPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
        }
        
        /**
         * Request exact alarm permission for Android 12+
         */
        fun requestExactAlarmPermission(activity: Activity) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!hasExactAlarmPermission(activity)) {
                    AlertDialog.Builder(activity)
                        .setTitle("Exact Alarm Permission Required")
                        .setMessage("To ensure your reminders work accurately, please allow this app to schedule exact alarms in the system settings.")
                        .setPositiveButton("Open Settings") { _, _ ->
                            try {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.fromParts("package", activity.packageName, null)
                                }
                                activity.startActivity(intent)
                            } catch (e: Exception) {
                                Log.e(TAG, "Error opening exact alarm settings", e)
                            }
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
        }
        
        /**
         * Check all required permissions for reminders
         */
        fun checkAllReminderPermissions(activity: Activity): Boolean {
            val hasNotification = hasNotificationPermission(activity)
            val hasExactAlarm = hasExactAlarmPermission(activity)
            
            Log.d(TAG, "Notification permission: $hasNotification, Exact alarm permission: $hasExactAlarm")
            
            if (!hasNotification) {
                requestNotificationPermission(activity)
                return false
            }
            
            if (!hasExactAlarm) {
                requestExactAlarmPermission(activity)
                return false
            }
            
            return true
        }
    }
}
