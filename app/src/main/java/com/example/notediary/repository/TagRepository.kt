package com.example.notediary.repository

import androidx.lifecycle.LiveData
import com.example.notediary.data.*

class TagRepository(private val tagDao: TagDao) {
    
    fun getAllTags(): LiveData<List<Tag>> {
        return tagDao.getAllTags()
    }
    
    suspend fun getTagById(id: Long): Tag? {
        return tagDao.getTagById(id)
    }
    
    suspend fun getTagByName(name: String): Tag? {
        return tagDao.getTagByName(name)
    }
    
    suspend fun insertTag(tag: Tag): Long {
        return tagDao.insertTag(tag)
    }
    
    suspend fun updateTag(tag: Tag) {
        tagDao.updateTag(tag)
    }
    
    suspend fun deleteTag(tag: Tag) {
        tagDao.deleteTag(tag)
    }
    
    suspend fun deleteTagById(id: Long) {
        tagDao.deleteTagById(id)
    }
    
    fun getTagsForNote(noteId: Long): LiveData<List<Tag>> {
        return tagDao.getTagsForNote(noteId)
    }

    suspend fun getTagsForNoteSync(noteId: Long): List<Tag> {
        return tagDao.getTagsForNoteSync(noteId)
    }
    
    fun getNotesForTag(tagId: Long): LiveData<List<Note>> {
        return tagDao.getNotesForTag(tagId)
    }
    
    suspend fun addTagToNote(noteId: Long, tagId: Long) {
        tagDao.insertNoteTag(NoteTag(noteId, tagId))
    }
    
    suspend fun removeTagFromNote(noteId: Long, tagId: Long) {
        tagDao.deleteNoteTag(noteId, tagId)
    }
    
    suspend fun removeAllTagsFromNote(noteId: Long) {
        tagDao.deleteAllTagsForNote(noteId)
    }
    
    suspend fun setTagsForNote(noteId: Long, tagIds: List<Long>) {
        // Remove all existing tags for this note
        tagDao.deleteAllTagsForNote(noteId)

        // Add new tags
        tagIds.forEach { tagId ->
            tagDao.insertNoteTag(NoteTag(noteId, tagId))
        }
    }

    suspend fun getNoteCountForTag(tagId: Long): Int {
        return tagDao.getNoteCountForTag(tagId)
    }

    // Sync methods for backup
    suspend fun getAllTagsSync(): List<Tag> {
        return tagDao.getAllTagsSync()
    }
}
