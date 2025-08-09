package com.example.notediary.utils

import com.example.notediary.data.CalendarDay
import com.example.notediary.data.Note
import java.util.*

object CalendarHelper {

    fun generateCalendarDays(year: Int, month: Int, notes: List<Note> = emptyList()): List<CalendarDay> {
        return generateCalendarDaysWithReminders(year, month, notes, emptyList())
    }

    fun generateCalendarDaysWithReminders(year: Int, month: Int, notes: List<Note>, reminderNotes: List<Note>): List<CalendarDay> {
        val calendar = Calendar.getInstance()
        val today = Calendar.getInstance()
        val calendarDays = mutableListOf<CalendarDay>()
        
        // Set to first day of the month
        calendar.set(year, month, 1, 0, 0, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        
        // Get first day of week for this month
        val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        
        // Add days from previous month to fill the first week
        val prevMonth = if (month == 0) 11 else month - 1
        val prevYear = if (month == 0) year - 1 else year
        calendar.set(prevYear, prevMonth, 1)
        val daysInPrevMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        
        // Calculate how many days from previous month to show
        val daysFromPrevMonth = (firstDayOfWeek - Calendar.SUNDAY + 7) % 7
        
        for (i in daysFromPrevMonth downTo 1) {
            val dayNumber = daysInPrevMonth - i + 1
            calendar.set(prevYear, prevMonth, dayNumber, 0, 0, 0)
            calendar.set(Calendar.MILLISECOND, 0)

            val dayNotes = getNotesForDate(calendar.time, notes)
            val dayReminderNotes = getReminderNotesForDate(calendar.time, reminderNotes)
            calendarDays.add(
                CalendarDay(
                    date = calendar.time,
                    dayNumber = dayNumber,
                    isCurrentMonth = false,
                    isToday = false,
                    notes = dayNotes,
                    reminderNotes = dayReminderNotes
                )
            )
        }
        
        // Add days of current month
        for (day in 1..daysInMonth) {
            calendar.set(year, month, day, 0, 0, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            
            val isToday = calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                         calendar.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
                         calendar.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH)
            
            val dayNotes = getNotesForDate(calendar.time, notes)
            val dayReminderNotes = getReminderNotesForDate(calendar.time, reminderNotes)
            calendarDays.add(
                CalendarDay(
                    date = calendar.time,
                    dayNumber = day,
                    isCurrentMonth = true,
                    isToday = isToday,
                    notes = dayNotes,
                    reminderNotes = dayReminderNotes
                )
            )
        }
        
        // Add days from next month to fill the last week
        val nextMonth = if (month == 11) 0 else month + 1
        val nextYear = if (month == 11) year + 1 else year
        
        val totalCells = 42 // 6 weeks * 7 days
        val remainingCells = totalCells - calendarDays.size
        
        for (day in 1..remainingCells) {
            calendar.set(nextYear, nextMonth, day, 0, 0, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            
            val dayNotes = getNotesForDate(calendar.time, notes)
            val dayReminderNotes = getReminderNotesForDate(calendar.time, reminderNotes)
            calendarDays.add(
                CalendarDay(
                    date = calendar.time,
                    dayNumber = day,
                    isCurrentMonth = false,
                    isToday = false,
                    notes = dayNotes,
                    reminderNotes = dayReminderNotes
                )
            )
        }
        
        return calendarDays
    }
    
    private fun getNotesForDate(date: Date, notes: List<Note>): List<Note> {
        val calendar = Calendar.getInstance()
        calendar.time = date
        val startOfDay = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_MONTH, 1)
        val endOfDay = calendar.timeInMillis - 1

        return notes.filter { note ->
            val noteTime = note.createdAt.time
            noteTime >= startOfDay && noteTime <= endOfDay && !note.isDeleted && !note.isArchived
        }
    }

    private fun getReminderNotesForDate(date: Date, reminderNotes: List<Note>): List<Note> {
        val calendar = Calendar.getInstance()
        calendar.time = date
        val startOfDay = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_MONTH, 1)
        val endOfDay = calendar.timeInMillis - 1

        return reminderNotes.filter { note ->
            note.reminderDateTime?.let { reminderTime ->
                val reminderTimeMillis = reminderTime.time
                reminderTimeMillis >= startOfDay && reminderTimeMillis <= endOfDay && !note.isDeleted && !note.isArchived
            } ?: false
        }
    }
    
    fun getMonthName(month: Int): String {
        val monthNames = arrayOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        return monthNames[month]
    }
    
    fun getDayOfWeekHeaders(): List<String> {
        return listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    }
}
