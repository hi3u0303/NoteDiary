package com.example.notediary

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.notediary.data.Note
import com.example.notediary.data.Priority
import com.example.notediary.receiver.ReminderBroadcastReceiver
import com.example.notediary.utils.AlarmScheduler
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.*

@RunWith(AndroidJUnit4::class)
@Config(sdk = [28])
class ReminderNotificationTest {
    
    private lateinit var context: Context
    private lateinit var alarmScheduler: AlarmScheduler
    private lateinit var reminderReceiver: ReminderBroadcastReceiver
    
    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        alarmScheduler = AlarmScheduler(context)
        reminderReceiver = ReminderBroadcastReceiver()
    }
    
    @Test
    fun testAlarmSchedulerCanScheduleReminder() {
        // Create a test note with reminder
        val futureTime = Calendar.getInstance().apply {
            add(Calendar.MINUTE, 5) // 5 minutes from now
        }.time
        
        val testNote = Note(
            id = 1L,
            title = "Test Reminder Note",
            content = "This is a test note with reminder",
            createdAt = Date(),
            updatedAt = Date(),
            category = "Test",
            reminderDateTime = futureTime,
            priority = Priority.MEDIUM
        )
        
        // Test scheduling reminder
        try {
            alarmScheduler.scheduleReminder(testNote)
            println("✅ Alarm scheduled successfully for note: ${testNote.title}")
        } catch (e: Exception) {
            println("❌ Failed to schedule alarm: ${e.message}")
            throw e
        }
    }
    
    @Test
    fun testAlarmSchedulerCanCancelReminder() {
        val noteId = 1L
        
        // Test canceling reminder
        try {
            alarmScheduler.cancelReminder(noteId)
            println("✅ Alarm cancelled successfully for note ID: $noteId")
        } catch (e: Exception) {
            println("❌ Failed to cancel alarm: ${e.message}")
            throw e
        }
    }
    
    @Test
    fun testReminderBroadcastReceiverHandlesIntent() {
        // Create test intent
        val intent = Intent(ReminderBroadcastReceiver.ACTION_REMINDER).apply {
            putExtra(ReminderBroadcastReceiver.EXTRA_NOTE_ID, 1L)
        }
        
        // Test receiver
        try {
            reminderReceiver.onReceive(context, intent)
            println("✅ Broadcast receiver handled intent successfully")
        } catch (e: Exception) {
            println("❌ Failed to handle broadcast: ${e.message}")
            throw e
        }
    }
    
    @Test
    fun testCanScheduleExactAlarms() {
        val canSchedule = alarmScheduler.canScheduleExactAlarms()
        println("Can schedule exact alarms: $canSchedule")
        
        // This should always be true in test environment
        assert(canSchedule)
    }
}
