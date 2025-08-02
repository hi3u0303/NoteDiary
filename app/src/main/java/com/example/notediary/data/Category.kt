package com.example.notediary.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val noteCount: Int = 0,
    val color: String = "#4CAF50", // Default green color
    val isDefault: Boolean = false // For built-in categories like "Personal", "Work", etc.
)
