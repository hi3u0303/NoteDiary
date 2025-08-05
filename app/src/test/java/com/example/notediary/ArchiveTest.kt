package com.example.notediary

import com.example.notediary.data.Note
import com.example.notediary.data.Priority
import org.junit.Test
import org.junit.Assert.*
import java.util.Date

/**
 * Test class for Archive functionality
 */
class ArchiveTest {

    @Test
    fun testNoteArchiveStatus() {
        val currentDate = Date()
        
        // Create a note that is not archived
        val note = Note(
            id = 1,
            title = "Test Note",
            content = "This is a test note",
            createdAt = currentDate,
            updatedAt = currentDate,
            category = "Test",
            isFavorite = false,
            isArchived = false,
            priority = Priority.MEDIUM
        )
        
        // Verify note is not archived initially
        assertFalse("Note should not be archived initially", note.isArchived)
        
        // Archive the note
        val archivedNote = note.copy(isArchived = true)
        assertTrue("Note should be archived", archivedNote.isArchived)
        
        // Unarchive the note
        val unarchivedNote = archivedNote.copy(isArchived = false)
        assertFalse("Note should not be archived after unarchiving", unarchivedNote.isArchived)
    }
    
    @Test
    fun testArchiveNoteProperties() {
        val currentDate = Date()
        
        val note = Note(
            id = 2,
            title = "Archive Test",
            content = "Testing archive functionality",
            createdAt = currentDate,
            updatedAt = currentDate,
            category = "Archive",
            isFavorite = true,
            isArchived = true,
            priority = Priority.HIGH
        )
        
        // Verify all properties are preserved when archived
        assertEquals("Title should be preserved", "Archive Test", note.title)
        assertEquals("Content should be preserved", "Testing archive functionality", note.content)
        assertEquals("Category should be preserved", "Archive", note.category)
        assertTrue("Favorite status should be preserved", note.isFavorite)
        assertTrue("Archive status should be true", note.isArchived)
        assertEquals("Priority should be preserved", Priority.HIGH, note.priority)
    }
    
    @Test
    fun testMultipleNotesArchiveStatus() {
        val currentDate = Date()
        
        val notes = listOf(
            Note(1, "Note 1", "Content 1", currentDate, currentDate, "Test", false, false, false, false, null, Priority.LOW),
            Note(2, "Note 2", "Content 2", currentDate, currentDate, "Test", true, false, false, false, null, Priority.MEDIUM),
            Note(3, "Note 3", "Content 3", currentDate, currentDate, "Test", false, true, true, false, null, Priority.HIGH)
        )
        
        // Filter archived notes
        val archivedNotes = notes.filter { it.isArchived }
        val activeNotes = notes.filter { !it.isArchived }
        
        assertEquals("Should have 1 archived note", 1, archivedNotes.size)
        assertEquals("Should have 2 active notes", 2, activeNotes.size)
        
        // Verify the archived note
        val archivedNote = archivedNotes.first()
        assertEquals("Archived note should be Note 3", "Note 3", archivedNote.title)
        assertTrue("Note should be archived", archivedNote.isArchived)
    }
}
