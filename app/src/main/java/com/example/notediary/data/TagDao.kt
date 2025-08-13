package com.example.notediary.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface TagDao {
    
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): LiveData<List<Tag>>
    
    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getTagById(id: Long): Tag?
    
    @Query("SELECT * FROM tags WHERE name = :name")
    suspend fun getTagByName(name: String): Tag?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: Tag): Long
    
    @Update
    suspend fun updateTag(tag: Tag)
    
    @Delete
    suspend fun deleteTag(tag: Tag)
    
    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteTagById(id: Long)
    
    // Get tags for a specific note
    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN note_tags nt ON t.id = nt.tagId
        WHERE nt.noteId = :noteId
        ORDER BY t.name ASC
    """)
    fun getTagsForNote(noteId: Long): LiveData<List<Tag>>

    // Get tags for a specific note (suspend version)
    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN note_tags nt ON t.id = nt.tagId
        WHERE nt.noteId = :noteId
        ORDER BY t.name ASC
    """)
    suspend fun getTagsForNoteSync(noteId: Long): List<Tag>
    
    // Get notes for a specific tag
    @Query("""
        SELECT n.* FROM notes n
        INNER JOIN note_tags nt ON n.id = nt.noteId
        WHERE nt.tagId = :tagId
        ORDER BY n.updatedAt DESC
    """)
    fun getNotesForTag(tagId: Long): LiveData<List<Note>>
    
    // Insert note-tag relationship
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteTag(noteTag: NoteTag)
    
    // Delete note-tag relationship
    @Query("DELETE FROM note_tags WHERE noteId = :noteId AND tagId = :tagId")
    suspend fun deleteNoteTag(noteId: Long, tagId: Long)
    
    // Delete all tags for a note
    @Query("DELETE FROM note_tags WHERE noteId = :noteId")
    suspend fun deleteAllTagsForNote(noteId: Long)
    
    // Get all note-tag relationships
    @Query("SELECT * FROM note_tags")
    suspend fun getAllNoteTags(): List<NoteTag>

    // Get note count for a specific tag
    @Query("""
        SELECT COUNT(*) FROM note_tags nt
        INNER JOIN notes n ON nt.noteId = n.id
        WHERE nt.tagId = :tagId AND n.isDeleted = 0
    """)
    suspend fun getNoteCountForTag(tagId: Long): Int

    // Sync methods for backup
    @Query("SELECT * FROM tags ORDER BY name ASC")
    suspend fun getAllTagsSync(): List<Tag>
}
