package com.example.notediary.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val createdAt: Date,
    val updatedAt: Date,
    val category: String = "General",
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val priority: Priority = Priority.MEDIUM,
    val audioPath: String? = null, // Path to audio recording file
    val reminderDateTime: Date? = null, // Date and time for reminder
    val componentsData: String? = null, // JSON string of note components
    val themeId: Int = 0, // Theme background ID (0 = default, 1-10 = theme backgrounds)
    val isLocked: Boolean = false, // Whether the note is locked with PIN
    val lockPin: String? = null // Hashed PIN for the note (null if not locked)
)

enum class Priority(val value: Int, val displayName: String) {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High"),
    URGENT(4, "Urgent")
}
