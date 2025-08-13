package com.example.notediary.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.notediary.data.NoteDatabase
import com.example.notediary.service.NotificationService
import com.example.notediary.utils.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderBroadcastReceiver : BroadcastReceiver() {
    
    companion object {
        const val EXTRA_NOTE_ID = "note_id"
        const val ACTION_REMINDER = "com.example.notediary.REMINDER"
        private const val TAG = "ReminderReceiver"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "Received broadcast: ${intent.action}")

        when (intent.action) {
            ACTION_REMINDER -> {
                val noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1L)

                if (noteId != -1L) {
                    Log.d(TAG, "Processing reminder for note ID: $noteId")

                    // Use coroutine to fetch note from database
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val database = NoteDatabase.getDatabase(context)
                            val note = database.noteDao().getNoteById(noteId)

                            if (note != null && !note.isDeleted && !note.isArchived) {
                                Log.d(TAG, "Showing notification for note: ${note.title}")
                                NotificationService.showReminderNotification(context, note)
                            } else {
                                Log.w(TAG, "Note not found or deleted/archived: $noteId")
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error processing reminder", e)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                } else {
                    Log.w(TAG, "Invalid note ID in reminder intent")
                }
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                Log.d(TAG, "Device rebooted, rescheduling all reminders")

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val alarmScheduler = AlarmScheduler(context)
                        alarmScheduler.rescheduleAllReminders()
                        Log.d(TAG, "All reminders rescheduled successfully")
                    } catch (e: Exception) {
                        Log.e(TAG, "Error rescheduling reminders after boot", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
