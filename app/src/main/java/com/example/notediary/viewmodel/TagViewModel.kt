package com.example.notediary.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.example.notediary.data.*
import com.example.notediary.repository.TagRepository
import kotlinx.coroutines.launch

class TagViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: TagRepository
    val allTags: LiveData<List<Tag>>
    
    init {
        val tagDao = NoteDatabase.getDatabase(application).tagDao()
        repository = TagRepository(tagDao)
        allTags = repository.getAllTags()
    }
    
    fun insertTag(name: String, color: String = "#2196F3") {
        viewModelScope.launch {
            val tag = Tag(
                name = name,
                color = color
            )
            repository.insertTag(tag)
        }
    }
    
    fun updateTag(tag: Tag) {
        viewModelScope.launch {
            repository.updateTag(tag)
        }
    }
    
    fun deleteTag(tag: Tag) {
        viewModelScope.launch {
            repository.deleteTag(tag)
        }
    }
    
    fun getTagsForNote(noteId: Long): LiveData<List<Tag>> {
        return repository.getTagsForNote(noteId)
    }

    suspend fun getTagsForNoteSync(noteId: Long): List<Tag> {
        return repository.getTagsForNoteSync(noteId)
    }
    
    fun addTagToNote(noteId: Long, tagId: Long) {
        viewModelScope.launch {
            repository.addTagToNote(noteId, tagId)
        }
    }
    
    fun removeTagFromNote(noteId: Long, tagId: Long) {
        viewModelScope.launch {
            repository.removeTagFromNote(noteId, tagId)
        }
    }
    
    fun setTagsForNote(noteId: Long, tagIds: List<Long>) {
        viewModelScope.launch {
            repository.setTagsForNote(noteId, tagIds)
        }
    }
    
    suspend fun getTagByName(name: String): Tag? {
        return repository.getTagByName(name)
    }

    suspend fun getNoteCountForTagSync(tagId: Long): Int {
        return repository.getNoteCountForTag(tagId)
    }

    suspend fun getTagById(id: Long): Tag? {
        return repository.getTagById(id)
    }

    fun getNotesForTag(tagId: Long): LiveData<List<Note>> {
        return repository.getNotesForTag(tagId)
    }
}
