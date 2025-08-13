package com.example.notediary.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface NoteDao {
    
    @Query("SELECT * FROM notes WHERE isArchived = 0 AND isDeleted = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllNotes(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isArchived = 1 AND isDeleted = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getArchivedNotes(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun getDeletedNotes(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE (title LIKE :searchQuery OR content LIKE :searchQuery) AND isArchived = 0 AND isDeleted = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun searchNotes(searchQuery: String): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE category = :category AND isArchived = 0 AND isDeleted = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getNotesByCategory(category: String): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isFavorite = 1 AND isArchived = 0 AND isDeleted = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getFavoriteNotes(): LiveData<List<Note>>
    
    @Query("SELECT DISTINCT category FROM notes ORDER BY category ASC")
    fun getAllCategories(): LiveData<List<String>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note): Long
    
    @Update
    suspend fun updateNote(note: Note)
    
    @Delete
    suspend fun deleteNote(note: Note)
    
    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)
    
    @Query("SELECT * FROM notes WHERE id = :noteId")
    suspend fun getNoteById(noteId: Long): Note?

    @Query("SELECT * FROM notes WHERE id = :noteId")
    fun getNoteByIdLiveData(noteId: Long): LiveData<Note?>

    @Query("UPDATE notes SET category = :newCategoryName WHERE category = :oldCategoryName")
    suspend fun updateNotesCategory(oldCategoryName: String, newCategoryName: String)

    @Query("UPDATE notes SET isArchived = :isArchived WHERE id = :noteId")
    suspend fun updateNoteArchiveStatus(noteId: Long, isArchived: Boolean)

    @Query("UPDATE notes SET isPinned = :isPinned WHERE id = :noteId")
    suspend fun updateNotePinStatus(noteId: Long, isPinned: Boolean)

    @Query("UPDATE notes SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun updateNoteFavoriteStatus(noteId: Long, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET isFavorite = :isFavorite WHERE id = :noteId")
    suspend fun updateNoteFavoriteStatusOnly(noteId: Long, isFavorite: Boolean)

    @Query("UPDATE notes SET isDeleted = :isDeleted, deletedAt = :deletedAt WHERE id = :noteId")
    suspend fun updateNoteDeleteStatus(noteId: Long, isDeleted: Boolean, deletedAt: Long?)

    @Query("UPDATE notes SET isDeleted = 0, deletedAt = null WHERE id = :noteId")
    suspend fun restoreNote(noteId: Long)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun permanentlyDeleteNoteById(noteId: Long)

    @Query("SELECT * FROM notes WHERE reminderDateTime IS NOT NULL AND isDeleted = 0 AND isArchived = 0 ORDER BY reminderDateTime ASC")
    fun getNotesWithReminders(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE DATE(reminderDateTime/1000, 'unixepoch') = DATE(:date/1000, 'unixepoch') AND isDeleted = 0 AND isArchived = 0 ORDER BY reminderDateTime ASC")
    fun getNotesByReminderDate(date: Long): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isDeleted = 1 AND deletedAt < :cutoffTime")
    suspend fun getOldDeletedNotes(cutoffTime: Long): List<Note>

    @Query("DELETE FROM notes WHERE isDeleted = 1 AND deletedAt < :cutoffTime")
    suspend fun deleteOldDeletedNotes(cutoffTime: Long): Int

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()

    // Advanced filter methods
    @Query("SELECT * FROM notes WHERE isArchived = 0 AND isDeleted = 0 AND priority = :priority ORDER BY isPinned DESC, updatedAt DESC")
    fun getNotesByPriority(priority: Priority): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isArchived = 0 AND isDeleted = 0 AND isPinned = 1 ORDER BY updatedAt DESC")
    fun getPinnedNotes(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isArchived = 0 AND isDeleted = 0 AND audioPath IS NOT NULL ORDER BY isPinned DESC, updatedAt DESC")
    fun getNotesWithAudio(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isArchived = 0 AND isDeleted = 0 AND createdAt >= :startDate AND createdAt <= :endDate ORDER BY isPinned DESC, updatedAt DESC")
    fun getNotesByDateRange(startDate: Long, endDate: Long): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isArchived = 0 AND isDeleted = 0 AND category = :category AND priority = :priority ORDER BY isPinned DESC, updatedAt DESC")
    fun getNotesByCategoryAndPriority(category: String, priority: Priority): LiveData<List<Note>>

    // Sync methods for backup
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    suspend fun getAllNotesSync(): List<Note>

    @Query("SELECT * FROM notes WHERE reminderDateTime IS NOT NULL AND isDeleted = 0 AND isArchived = 0 ORDER BY reminderDateTime ASC")
    suspend fun getNotesWithRemindersSync(): List<Note>
}
