package com.example.notediary.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [androidx.room.Index(value = ["name"], unique = true)]
)
data class Category(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val noteCount: Int = 0,
    val color: String = "#4CAF50", // Default green color
    val isDefault: Boolean = false, // For built-in categories like "Personal", "Work", etc.
    val isActive: Boolean = false // Only one category can be active at a time
)
