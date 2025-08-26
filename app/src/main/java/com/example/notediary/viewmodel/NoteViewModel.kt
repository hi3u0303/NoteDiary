package com.example.notediary.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.map
import com.example.notediary.data.Note
import com.example.notediary.data.NoteDatabase
import com.example.notediary.data.Priority
import com.example.notediary.repository.NoteRepository
import kotlinx.coroutines.launch
import java.util.Date

class NoteViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: NoteRepository
    private val _searchQuery = MutableLiveData<String>()
    
    val allNotes: LiveData<List<Note>>
    val archivedNotes: LiveData<List<Note>>
    val searchResults: LiveData<List<Note>>
    val categories: LiveData<List<String>>

    private val _sortType = MutableLiveData<String>()
    val sortType: LiveData<String> = _sortType
    
    init {
        val noteDao = NoteDatabase.getDatabase(application).noteDao()
        repository = NoteRepository(noteDao)

        allNotes = repository.getAllNotes()
        archivedNotes = repository.getArchivedNotes()
        categories = repository.getAllCategories()

        searchResults = _searchQuery.switchMap { query ->
            if (query.isNullOrBlank()) {
                repository.getAllNotes()
            } else {
                repository.searchNotes(query)
            }
        }

        // Initialize search with empty query to show all notes
        _searchQuery.value = ""
    }

    fun searchNotes(query: String) {
        _searchQuery.value = query
    }
    
    fun insertNote(
        title: String,
        content: String,
        category: String = "General",
        isFavorite: Boolean = false,
        isPinned: Boolean = false,
        priority: Priority = Priority.MEDIUM,
        audioPath: String? = null,
        reminderDateTime: Date? = null,
        componentsData: String? = null,
        themeId: Int = 0,
        customCreationDate: Date? = null
    ) {
        viewModelScope.launch {
            // Auto-create category if it doesn't exist (only for non-empty, non-General categories)
            if (category.isNotBlank() && category != "General") {
                val categoryRepository = com.example.notediary.repository.CategoryRepository(
                    com.example.notediary.data.NoteDatabase.getDatabase(getApplication()).categoryDao()
                )
                categoryRepository.ensureCategoryExists(category)
            }

            val currentDate = Date()
            val creationDate = customCreationDate ?: currentDate
            val note = Note(
                title = title,
                content = content,
                createdAt = creationDate,
                updatedAt = currentDate,
                category = category,
                isFavorite = isFavorite,
                isPinned = isPinned,
                priority = priority,
                audioPath = audioPath,
                reminderDateTime = reminderDateTime,
                componentsData = componentsData,
                themeId = themeId
            )
            repository.insertNote(note)
        }
    }

    suspend fun insertNoteAndGetId(
        title: String,
        content: String,
        category: String = "General",
        isFavorite: Boolean = false,
        isPinned: Boolean = false,
        priority: Priority = Priority.MEDIUM,
        audioPath: String? = null,
        reminderDateTime: Date? = null,
        componentsData: String? = null,
        themeId: Int = 0,
        customCreationDate: Date? = null
    ): Long {
        // Auto-create category if it doesn't exist (only for non-empty, non-General categories)
        if (category.isNotBlank() && category != "General") {
            val categoryRepository = com.example.notediary.repository.CategoryRepository(
                com.example.notediary.data.NoteDatabase.getDatabase(getApplication()).categoryDao()
            )
            categoryRepository.ensureCategoryExists(category)
        }

        val currentDate = customCreationDate ?: Date()
        val note = Note(
            title = title,
            content = content,
            createdAt = currentDate,
            updatedAt = currentDate,
            category = category,
            isFavorite = isFavorite,
            isPinned = isPinned,
            priority = priority,
            audioPath = audioPath,
            reminderDateTime = reminderDateTime,
            componentsData = componentsData,
            themeId = themeId
        )
        return repository.insertNote(note)
    }

    fun updateNote(note: Note) {
        viewModelScope.launch {
            val updatedNote = note.copy(updatedAt = Date())
            repository.updateNote(updatedNote)
        }
    }
    
    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }
    
    fun toggleFavorite(note: Note) {
        viewModelScope.launch {
            // The note object already has the updated favorite status from adapter
            // Use the method that doesn't update updatedAt to preserve position
            repository.updateNoteFavoriteStatusOnly(note.id, note.isFavorite)
        }
    }
    
    fun getNotesByCategory(category: String): LiveData<List<Note>> {
        return repository.getNotesByCategory(category)
    }
    
    fun getFavoriteNotes(): LiveData<List<Note>> {
        return repository.getFavoriteNotes()
    }

    fun getNoteById(id: Long): LiveData<Note?> {
        return repository.getNoteByIdLiveData(id)
    }

    suspend fun getNoteByIdSync(id: Long): Note? {
        return repository.getNoteById(id)
    }

    fun updateNoteArchiveStatus(noteId: Long, isArchived: Boolean) {
        viewModelScope.launch {
            repository.updateNoteArchiveStatus(noteId, isArchived)
        }
    }

    fun togglePin(note: Note) {
        viewModelScope.launch {
            repository.updateNotePinStatus(note.id, !note.isPinned)
        }
    }

    fun setSortType(sortType: String) {
        _sortType.value = sortType
    }

    fun getDeletedNotes(): LiveData<List<Note>> {
        return repository.getDeletedNotes()
    }

    fun moveToRecycleBin(noteId: Long) {
        viewModelScope.launch {
            repository.moveToRecycleBin(noteId)
        }
    }

    fun restoreFromRecycleBin(noteId: Long) {
        viewModelScope.launch {
            repository.restoreFromRecycleBin(noteId)
        }
    }

    fun permanentlyDeleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.permanentlyDeleteNote(noteId)
        }
    }

    fun cleanupOldDeletedNotes() {
        viewModelScope.launch {
            val deletedCount = repository.cleanupOldDeletedNotes()
            if (deletedCount > 0) {
                // You can emit this to UI if needed
                android.util.Log.d("NoteViewModel", "Cleaned up $deletedCount old deleted notes")
            }
        }
    }

    suspend fun getOldDeletedNotesCount(): Int {
        return repository.getOldDeletedNotes().size
    }

    fun getNotesWithReminders(): LiveData<List<Note>> {
        return repository.getNotesWithReminders()
    }

    fun getNotesByReminderDate(date: Long): LiveData<List<Note>> {
        return repository.getNotesByReminderDate(date)
    }

    fun deleteAllNotes() {
        viewModelScope.launch {
            repository.deleteAllNotes()
        }
    }

    // Advanced filter methods
    fun getNotesByPriority(priority: Priority): LiveData<List<Note>> {
        return repository.getNotesByPriority(priority)
    }

    fun getPinnedNotes(): LiveData<List<Note>> {
        return repository.getPinnedNotes()
    }

    fun getNotesWithAudio(): LiveData<List<Note>> {
        return repository.getNotesWithAudio()
    }

    fun getNotesByDateRange(startDate: Long, endDate: Long): LiveData<List<Note>> {
        return repository.getNotesByDateRange(startDate, endDate)
    }

    fun getNotesByCategoryAndPriority(category: String, priority: Priority): LiveData<List<Note>> {
        return repository.getNotesByCategoryAndPriority(category, priority)
    }
}
