package com.example.notediary

import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.notediary.data.Note
import com.example.notediary.data.Priority
import com.example.notediary.service.NotificationService
import com.example.notediary.utils.AlarmScheduler
import com.example.notediary.utils.NotificationPermissionHelper
import com.example.notediary.viewmodel.NoteViewModel
import kotlinx.coroutines.launch
import java.util.*

class TestReminderActivity : AppCompatActivity() {
    
    private lateinit var noteViewModel: NoteViewModel
    private lateinit var alarmScheduler: AlarmScheduler
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Create simple layout programmatically
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }
        
        // Initialize components
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
        alarmScheduler = AlarmScheduler(this)
        
        // Create notification channel
        NotificationService.createNotificationChannel(this)

        // Request permissions
        NotificationPermissionHelper.checkAllReminderPermissions(this)

        // Button to test immediate notification
        val btnTestNotification = Button(this).apply {
            text = "Test Immediate Notification"
            setOnClickListener {
                testImmediateNotification()
            }
        }
        
        // Button to test scheduled reminder (1 minute from now)
        val btnTestScheduledReminder = Button(this).apply {
            text = "Test Scheduled Reminder (1 min)"
            setOnClickListener {
                testScheduledReminder()
            }
        }
        
        // Button to test creating note with reminder
        val btnTestCreateNoteWithReminder = Button(this).apply {
            text = "Create Note with Reminder (2 min)"
            setOnClickListener {
                testCreateNoteWithReminder()
            }
        }

        // Button to test very short reminder (30 seconds)
        val btnTestShortReminder = Button(this).apply {
            text = "Test Short Reminder (30 sec)"
            setOnClickListener {
                testShortReminder()
            }
        }

        // Button to check notification settings
        val btnCheckSettings = Button(this).apply {
            text = "Check Notification Settings"
            setOnClickListener {
                checkNotificationSettings()
            }
        }

        layout.addView(btnTestNotification)
        layout.addView(btnTestScheduledReminder)
        layout.addView(btnTestShortReminder)
        layout.addView(btnTestCreateNoteWithReminder)
        layout.addView(btnCheckSettings)
        
        setContentView(layout)
        
        title = "Test Reminder Notifications"
    }
    
    private fun testImmediateNotification() {
        Log.d("TestReminder", "Testing immediate notification")

        val testNote = Note(
            id = 999L,
            title = "Test Immediate Notification",
            content = "This is a test notification shown immediately",
            createdAt = Date(),
            updatedAt = Date(),
            category = "Test",
            priority = Priority.HIGH
        )

        Log.d("TestReminder", "Showing notification for note: ${testNote.title}")
        NotificationService.showReminderNotification(this, testNote)
        Toast.makeText(this, "Immediate notification sent! Check notification panel.", Toast.LENGTH_LONG).show()
    }
    
    private fun testScheduledReminder() {
        Log.d("TestReminder", "Testing scheduled reminder")

        val futureTime = Calendar.getInstance().apply {
            add(Calendar.MINUTE, 1) // 1 minute from now
        }.time

        val testNote = Note(
            id = 998L,
            title = "Test Scheduled Reminder",
            content = "This reminder was scheduled 1 minute ago",
            createdAt = Date(),
            updatedAt = Date(),
            category = "Test",
            reminderDateTime = futureTime,
            priority = Priority.MEDIUM
        )

        Log.d("TestReminder", "Scheduling reminder for: ${futureTime}")
        alarmScheduler.scheduleReminder(testNote)
        Toast.makeText(this, "Reminder scheduled for 1 minute from now! Wait and check notification.", Toast.LENGTH_LONG).show()
    }

    private fun testShortReminder() {
        Log.d("TestReminder", "Testing short reminder (30 seconds)")

        val futureTime = Calendar.getInstance().apply {
            add(Calendar.SECOND, 30) // 30 seconds from now
        }.time

        val testNote = Note(
            id = 997L,
            title = "Test Short Reminder",
            content = "This reminder was scheduled 30 seconds ago",
            createdAt = Date(),
            updatedAt = Date(),
            category = "Test",
            reminderDateTime = futureTime,
            priority = Priority.HIGH
        )

        Log.d("TestReminder", "Scheduling short reminder for: ${futureTime}")
        alarmScheduler.scheduleReminder(testNote)
        Toast.makeText(this, "Reminder scheduled for 30 seconds! Watch for notification.", Toast.LENGTH_LONG).show()
    }
    
    private fun testCreateNoteWithReminder() {
        val futureTime = Calendar.getInstance().apply {
            add(Calendar.MINUTE, 2) // 2 minutes from now
        }.time
        
        lifecycleScope.launch {
            val noteId = noteViewModel.insertNoteAndGetId(
                title = "Test Note with Reminder",
                content = "This note was created with a 2-minute reminder",
                category = "Test",
                reminderDateTime = futureTime,
                priority = Priority.HIGH
            )
            
            // Schedule alarm for the new note
            val newNote = Note(
                id = noteId,
                title = "Test Note with Reminder",
                content = "This note was created with a 2-minute reminder",
                createdAt = Date(),
                updatedAt = Date(),
                category = "Test",
                reminderDateTime = futureTime,
                priority = Priority.HIGH
            )
            
            alarmScheduler.scheduleReminder(newNote)
            
            runOnUiThread {
                Toast.makeText(this@TestReminderActivity, 
                    "Note created with reminder in 2 minutes! Note ID: $noteId", 
                    Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun checkNotificationSettings() {
        Log.d("TestReminder", "Checking notification settings")

        val hasNotificationPermission = NotificationPermissionHelper.hasNotificationPermission(this)
        val hasExactAlarmPermission = NotificationPermissionHelper.hasExactAlarmPermission(this)

        val message = buildString {
            appendLine("📱 Notification Settings:")
            appendLine("• Notification Permission: ${if (hasNotificationPermission) "✅ Granted" else "❌ Denied"}")
            appendLine("• Exact Alarm Permission: ${if (hasExactAlarmPermission) "✅ Granted" else "❌ Denied"}")
            appendLine()
            appendLine("Android Version: ${Build.VERSION.SDK_INT}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")

            if (!hasNotificationPermission || !hasExactAlarmPermission) {
                appendLine()
                appendLine("⚠️ Some permissions are missing!")
                appendLine("Tap 'Open Settings' to grant permissions.")
            }
        }

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Notification Settings")
            .setMessage(message)
            .setPositiveButton("Open Settings") { _, _ ->
                if (!hasNotificationPermission) {
                    NotificationPermissionHelper.openNotificationSettings(this)
                } else if (!hasExactAlarmPermission) {
                    NotificationPermissionHelper.requestExactAlarmPermission(this)
                }
            }
            .setNegativeButton("Close", null)
            .show()

        Log.d("TestReminder", "Notification permission: $hasNotificationPermission")
        Log.d("TestReminder", "Exact alarm permission: $hasExactAlarmPermission")
    }
}
