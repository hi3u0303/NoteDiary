package com.example.notediary.repository

import androidx.lifecycle.LiveData
import com.example.notediary.data.Note
import com.example.notediary.data.NoteDao
import com.example.notediary.data.Priority


class NoteRepository(private val noteDao: NoteDao) {
    
    fun getAllNotes(): LiveData<List<Note>> = noteDao.getAllNotes()

    fun getArchivedNotes(): LiveData<List<Note>> = noteDao.getArchivedNotes()

    fun searchNotes(searchQuery: String): LiveData<List<Note>> {
        return noteDao.searchNotes("%$searchQuery%")
    }
    
    fun getNotesByCategory(category: String): LiveData<List<Note>> = 
        noteDao.getNotesByCategory(category)
    
    fun getFavoriteNotes(): LiveData<List<Note>> = noteDao.getFavoriteNotes()
    
    fun getAllCategories(): LiveData<List<String>> = noteDao.getAllCategories()
    
    suspend fun insertNote(note: Note): Long = noteDao.insertNote(note)
    
    suspend fun updateNote(note: Note) = noteDao.updateNote(note)
    
    suspend fun deleteNote(note: Note) = noteDao.deleteNote(note)
    
    suspend fun deleteNoteById(noteId: Long) = noteDao.deleteNoteById(noteId)
    
    suspend fun getNoteById(noteId: Long): Note? = noteDao.getNoteById(noteId)

    fun getNoteByIdLiveData(noteId: Long): LiveData<Note?> = noteDao.getNoteByIdLiveData(noteId)

    suspend fun updateNoteArchiveStatus(noteId: Long, isArchived: Boolean) =
        noteDao.updateNoteArchiveStatus(noteId, isArchived)

    suspend fun updateNotePinStatus(noteId: Long, isPinned: Boolean) =
        noteDao.updateNotePinStatus(noteId, isPinned)

    suspend fun updateNoteFavoriteStatus(noteId: Long, isFavorite: Boolean) =
        noteDao.updateNoteFavoriteStatus(noteId, isFavorite, System.currentTimeMillis())

    suspend fun updateNoteFavoriteStatusOnly(noteId: Long, isFavorite: Boolean) =
        noteDao.updateNoteFavoriteStatusOnly(noteId, isFavorite)

    fun getDeletedNotes(): LiveData<List<Note>> {
        return noteDao.getDeletedNotes()
    }

    suspend fun moveToRecycleBin(noteId: Long) {
        noteDao.updateNoteDeleteStatus(noteId, true, System.currentTimeMillis())
    }

    suspend fun restoreFromRecycleBin(noteId: Long) {
        noteDao.restoreNote(noteId)
    }

    suspend fun permanentlyDeleteNote(noteId: Long) {
        noteDao.permanentlyDeleteNoteById(noteId)
    }

    fun getNotesWithReminders(): LiveData<List<Note>> {
        return noteDao.getNotesWithReminders()
    }

    fun getNotesByReminderDate(date: Long): LiveData<List<Note>> {
        return noteDao.getNotesByReminderDate(date)
    }

    suspend fun cleanupOldDeletedNotes(): Int {
        val thirtyDaysAgo = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000L)
        return noteDao.deleteOldDeletedNotes(thirtyDaysAgo)
    }

    suspend fun getOldDeletedNotes(): List<Note> {
        val thirtyDaysAgo = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000L)
        return noteDao.getOldDeletedNotes(thirtyDaysAgo)
    }

    suspend fun deleteAllNotes() = noteDao.deleteAllNotes()

    // Advanced filter methods
    fun getNotesByPriority(priority: Priority): LiveData<List<Note>> =
        noteDao.getNotesByPriority(priority)

    fun getPinnedNotes(): LiveData<List<Note>> = noteDao.getPinnedNotes()

    fun getNotesWithAudio(): LiveData<List<Note>> = noteDao.getNotesWithAudio()

    fun getNotesByDateRange(startDate: Long, endDate: Long): LiveData<List<Note>> =
        noteDao.getNotesByDateRange(startDate, endDate)

    fun getNotesByCategoryAndPriority(category: String, priority: Priority): LiveData<List<Note>> =
        noteDao.getNotesByCategoryAndPriority(category, priority)

    // Sync methods for backup
    suspend fun getAllNotesSync(): List<Note> = noteDao.getAllNotesSync()
}
