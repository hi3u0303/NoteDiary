package com.example.notediary.data

import java.util.*

data class CalendarDay(
    val date: Date,
    val dayNumber: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val isSelected: Boolean = false,
    val notes: List<Note> = emptyList(),
    val reminderNotes: List<Note> = emptyList()
) {
    val noteCount: Int get() = notes.size
    val reminderCount: Int get() = reminderNotes.size

    fun hasNotes(): Boolean = notes.isNotEmpty()
    fun hasReminders(): Boolean = reminderNotes.isNotEmpty()

    fun getDateInMillis(): Long = date.time
}
