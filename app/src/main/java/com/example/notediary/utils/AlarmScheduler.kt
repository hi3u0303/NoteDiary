package com.example.notediary.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.notediary.data.Note
import com.example.notediary.receiver.ReminderBroadcastReceiver
import java.util.*

class AlarmScheduler(private val context: Context) {
    
    companion object {
        private const val TAG = "AlarmScheduler"
    }
    
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    
    /**
     * Schedule an alarm for the given note's reminder
     */
    fun scheduleReminder(note: Note) {
        Log.d(TAG, "Attempting to schedule reminder for note ${note.id}: ${note.title}")

        val reminderDateTime = note.reminderDateTime
        if (reminderDateTime == null) {
            Log.w(TAG, "Cannot schedule reminder: reminderDateTime is null for note ${note.id}")
            return
        }

        val reminderTimeMillis = reminderDateTime.time
        val currentTimeMillis = System.currentTimeMillis()

        Log.d(TAG, "Reminder time: $reminderDateTime (${reminderTimeMillis})")
        Log.d(TAG, "Current time: ${Date(currentTimeMillis)} (${currentTimeMillis})")
        Log.d(TAG, "Time difference: ${(reminderTimeMillis - currentTimeMillis) / 1000} seconds")

        // Don't schedule if the reminder time is in the past
        if (reminderTimeMillis <= currentTimeMillis) {
            Log.w(TAG, "Cannot schedule reminder: time is in the past for note ${note.id}")
            return
        }

        // Check if we can schedule exact alarms
        if (!canScheduleExactAlarms()) {
            Log.w(TAG, "Cannot schedule exact alarms - permission not granted")
            return
        }
        
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_REMINDER
            putExtra(ReminderBroadcastReceiver.EXTRA_NOTE_ID, note.id)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            note.id.toInt(), // Use note ID as request code to make it unique
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        try {
            Log.d(TAG, "Setting alarm with AlarmManager...")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Use setExactAndAllowWhileIdle for better reliability on newer Android versions
                Log.d(TAG, "Using setExactAndAllowWhileIdle for Android 6.0+")
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminderTimeMillis,
                    pendingIntent
                )
            } else {
                Log.d(TAG, "Using setExact for older Android versions")
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    reminderTimeMillis,
                    pendingIntent
                )
            }

            Log.d(TAG, "✅ Reminder scheduled successfully for note ${note.id} at ${Date(reminderTimeMillis)}")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to schedule reminder for note ${note.id}", e)
        }
    }
    
    /**
     * Cancel the alarm for the given note
     */
    fun cancelReminder(noteId: Long) {
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_REMINDER
            putExtra(ReminderBroadcastReceiver.EXTRA_NOTE_ID, noteId)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noteId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        try {
            alarmManager.cancel(pendingIntent)
            Log.d(TAG, "Reminder cancelled for note $noteId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cancel reminder for note $noteId", e)
        }
    }
    
    /**
     * Reschedule all reminders (useful after device reboot)
     */
    suspend fun rescheduleAllReminders() {
        try {
            val database = com.example.notediary.data.NoteDatabase.getDatabase(context)
            val notesWithReminders = database.noteDao().getNotesWithRemindersSync()
            
            Log.d(TAG, "Rescheduling ${notesWithReminders.size} reminders")
            
            for (note in notesWithReminders) {
                if (!note.isDeleted && !note.isArchived) {
                    scheduleReminder(note)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to reschedule reminders", e)
        }
    }
    
    /**
     * Check if exact alarm permission is granted (for Android 12+)
     */
    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * Test alarm scheduling with immediate broadcast (for debugging)
     */
    fun testAlarmImmediate(noteId: Long) {
        Log.d(TAG, "Testing immediate alarm for note $noteId")

        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_REMINDER
            putExtra(ReminderBroadcastReceiver.EXTRA_NOTE_ID, noteId)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noteId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            // Schedule alarm for 5 seconds from now for immediate testing
            val testTime = System.currentTimeMillis() + 5000

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    testTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    testTime,
                    pendingIntent
                )
            }

            Log.d(TAG, "✅ Test alarm scheduled for 5 seconds from now")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to schedule test alarm", e)
        }
    }
}
