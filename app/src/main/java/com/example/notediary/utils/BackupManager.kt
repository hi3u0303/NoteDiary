package com.example.notediary.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.notediary.data.Category
import com.example.notediary.data.Note
import com.example.notediary.data.Tag
import com.example.notediary.repository.CategoryRepository
import com.example.notediary.repository.NoteRepository
import com.example.notediary.repository.TagRepository
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class BackupManager(
    private val context: Context,
    private val noteRepository: NoteRepository,
    private val categoryRepository: CategoryRepository,
    private val tagRepository: TagRepository
) {
    private val gson: Gson = GsonBuilder()
        .setPrettyPrinting()
        .setDateFormat("yyyy-MM-dd HH:mm:ss")
        .create()

    data class BackupData(
        val version: String = "1.0",
        val timestamp: String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()),
        val notes: List<Note> = emptyList(),
        val categories: List<Category> = emptyList(),
        val tags: List<Tag> = emptyList()
    )

    suspend fun createBackup(): Result<File> = withContext(Dispatchers.IO) {
        try {
            // Get all data
            val notes = noteRepository.getAllNotesSync()
            val categories = categoryRepository.getAllCategoriesSync()
            val tags = tagRepository.getAllTagsSync()

            // Create backup data
            val backupData = BackupData(
                notes = notes,
                categories = categories,
                tags = tags
            )

            // Convert to JSON
            val jsonString = gson.toJson(backupData)

            // Create backup file
            val backupDir = File(context.getExternalFilesDir(null), "backups")
            if (!backupDir.exists()) {
                backupDir.mkdirs()
            }

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val backupFile = File(backupDir, "notediary_backup_$timestamp.json")

            // Write to file
            FileOutputStream(backupFile).use { fos ->
                fos.write(jsonString.toByteArray())
            }

            Log.d("BackupManager", "Backup created successfully: ${backupFile.absolutePath}")
            Result.success(backupFile)

        } catch (e: Exception) {
            Log.e("BackupManager", "Error creating backup", e)
            Result.failure(e)
        }
    }

    suspend fun restoreFromFile(file: File): Result<BackupData> = withContext(Dispatchers.IO) {
        try {
            // Read file content
            val jsonString = FileInputStream(file).use { fis ->
                fis.readBytes().toString(Charsets.UTF_8)
            }

            // Parse JSON
            val backupData = gson.fromJson(jsonString, BackupData::class.java)

            // Validate backup data
            if (backupData.version.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Invalid backup file format"))
            }

            // Restore data to database
            restoreData(backupData)

            Log.d("BackupManager", "Backup restored successfully from: ${file.absolutePath}")
            Result.success(backupData)

        } catch (e: Exception) {
            Log.e("BackupManager", "Error restoring backup", e)
            Result.failure(e)
        }
    }

    suspend fun restoreFromUri(uri: Uri): Result<BackupData> = withContext(Dispatchers.IO) {
        try {
            // Read content from URI
            val jsonString = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.readBytes().toString(Charsets.UTF_8)
            } ?: throw IOException("Cannot read from URI")

            // Parse JSON
            val backupData = gson.fromJson(jsonString, BackupData::class.java)

            // Validate backup data
            if (backupData.version.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Invalid backup file format"))
            }

            // Restore data to database
            restoreData(backupData)

            Log.d("BackupManager", "Backup restored successfully from URI")
            Result.success(backupData)

        } catch (e: Exception) {
            Log.e("BackupManager", "Error restoring backup from URI", e)
            Result.failure(e)
        }
    }

    private suspend fun restoreData(backupData: BackupData) {
        // Clear existing data (optional - you might want to merge instead)
        // noteRepository.deleteAllNotes()
        // categoryRepository.deleteAllCategories()
        // tagRepository.deleteAllTags()

        // Insert categories first (notes might reference them)
        backupData.categories.forEach { category ->
            try {
                categoryRepository.insertCategory(category)
            } catch (e: Exception) {
                Log.w("BackupManager", "Error inserting category: ${category.name}", e)
            }
        }

        // Insert tags
        backupData.tags.forEach { tag ->
            try {
                tagRepository.insertTag(tag)
            } catch (e: Exception) {
                Log.w("BackupManager", "Error inserting tag: ${tag.name}", e)
            }
        }

        // Insert notes
        backupData.notes.forEach { note ->
            try {
                noteRepository.insertNote(note)
            } catch (e: Exception) {
                Log.w("BackupManager", "Error inserting note: ${note.title}", e)
            }
        }
    }

    fun getBackupFiles(): List<File> {
        val backupDir = File(context.getExternalFilesDir(null), "backups")
        if (!backupDir.exists()) {
            return emptyList()
        }

        return backupDir.listFiles { file ->
            file.isFile && file.name.endsWith(".json") && file.name.startsWith("notediary_backup_")
        }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    fun deleteBackupFile(file: File): Boolean {
        return try {
            file.delete()
        } catch (e: Exception) {
            Log.e("BackupManager", "Error deleting backup file", e)
            false
        }
    }

    fun getBackupFileSize(file: File): String {
        val sizeInBytes = file.length()
        return when {
            sizeInBytes < 1024 -> "$sizeInBytes B"
            sizeInBytes < 1024 * 1024 -> "${sizeInBytes / 1024} KB"
            else -> "${sizeInBytes / (1024 * 1024)} MB"
        }
    }
}
