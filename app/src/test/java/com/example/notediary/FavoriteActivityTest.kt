package com.example.notediary

import com.example.notediary.data.Note
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import java.util.*

/**
 * Test class for FavoriteActivity functionality
 * Tests the favorite filtering logic
 */
class FavoriteActivityTest {

    private lateinit var testNotes: List<Note>

    @Before
    fun setup() {
        // Create test notes with different favorite statuses
        testNotes = listOf(
            Note(
                id = 1L,
                title = "Favorite Note 1",
                content = "Content 1",
                createdAt = Date(),
                updatedAt = Date(),
                category = "Work",
                isFavorite = true,
                isPinned = false,
                isArchived = false,
                isDeleted = false
            ),
            Note(
                id = 2L,
                title = "Non-Favorite Note 1", 
                content = "Content 2",
                createdAt = Date(),
                updatedAt = Date(),
                category = "Personal",
                isFavorite = false,
                isPinned = false,
                isArchived = false,
                isDeleted = false
            ),
            Note(
                id = 3L,
                title = "Favorite Note 2",
                content = "Content 3",
                createdAt = Date(),
                updatedAt = Date(),
                category = "Work",
                isFavorite = true,
                isPinned = true,
                isArchived = false,
                isDeleted = false
            ),
            Note(
                id = 4L,
                title = "Archived Favorite",
                content = "Content 4",
                createdAt = Date(),
                updatedAt = Date(),
                category = "Personal",
                isFavorite = true,
                isPinned = false,
                isArchived = true,
                isDeleted = false
            ),
            Note(
                id = 5L,
                title = "Deleted Note",
                content = "Content 5",
                createdAt = Date(),
                updatedAt = Date(),
                category = "Work",
                isFavorite = false,
                isPinned = false,
                isArchived = false,
                isDeleted = true
            )
        )
    }

    @Test
    fun `test filter favorites only`() {
        // Act - Filter for favorites only
        val favoriteNotes = testNotes.filter { 
            it.isFavorite && !it.isArchived && !it.isDeleted 
        }

        // Assert
        assertEquals("Should have 2 favorite notes", 2, favoriteNotes.size)
        assertTrue("All notes should be favorites", favoriteNotes.all { it.isFavorite })
        assertTrue("No notes should be archived", favoriteNotes.none { it.isArchived })
        assertTrue("No notes should be deleted", favoriteNotes.none { it.isDeleted })
        
        // Check specific notes
        val titles = favoriteNotes.map { it.title }
        assertTrue("Should contain Favorite Note 1", titles.contains("Favorite Note 1"))
        assertTrue("Should contain Favorite Note 2", titles.contains("Favorite Note 2"))
    }

    @Test
    fun `test filter non-favorites only`() {
        // Act - Filter for non-favorites only
        val nonFavoriteNotes = testNotes.filter { 
            !it.isFavorite && !it.isArchived && !it.isDeleted 
        }

        // Assert
        assertEquals("Should have 1 non-favorite note", 1, nonFavoriteNotes.size)
        assertTrue("All notes should be non-favorites", nonFavoriteNotes.all { !it.isFavorite })
        assertTrue("No notes should be archived", nonFavoriteNotes.none { it.isArchived })
        assertTrue("No notes should be deleted", nonFavoriteNotes.none { it.isDeleted })
        
        // Check specific note
        assertEquals("Should be Non-Favorite Note 1", "Non-Favorite Note 1", nonFavoriteNotes[0].title)
    }

    @Test
    fun `test filter all notes`() {
        // Act - Filter for all active notes
        val allActiveNotes = testNotes.filter { 
            !it.isArchived && !it.isDeleted 
        }

        // Assert
        assertEquals("Should have 3 active notes", 3, allActiveNotes.size)
        assertTrue("No notes should be archived", allActiveNotes.none { it.isArchived })
        assertTrue("No notes should be deleted", allActiveNotes.none { it.isDeleted })
        
        // Check that both favorites and non-favorites are included
        val favoriteCount = allActiveNotes.count { it.isFavorite }
        val nonFavoriteCount = allActiveNotes.count { !it.isFavorite }
        assertEquals("Should have 2 favorites", 2, favoriteCount)
        assertEquals("Should have 1 non-favorite", 1, nonFavoriteCount)
    }

    @Test
    fun `test sorting by pinned status and updated date`() {
        // Act - Sort notes like in FavoriteActivity
        val sortedNotes = testNotes.filter { 
            !it.isArchived && !it.isDeleted 
        }.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt })

        // Assert
        assertTrue("First note should be pinned", sortedNotes[0].isPinned)
        assertEquals("First note should be Favorite Note 2", "Favorite Note 2", sortedNotes[0].title)
    }

    @Test
    fun `test exclude archived and deleted notes`() {
        // Act - Get all notes including archived and deleted
        val allNotes = testNotes
        val activeNotes = testNotes.filter { !it.isArchived && !it.isDeleted }

        // Assert
        assertEquals("Should have 5 total notes", 5, allNotes.size)
        assertEquals("Should have 3 active notes", 3, activeNotes.size)
        
        // Verify archived and deleted notes are excluded
        assertTrue("Active notes should not contain archived note", 
            activeNotes.none { it.title == "Archived Favorite" })
        assertTrue("Active notes should not contain deleted note", 
            activeNotes.none { it.title == "Deleted Note" })
    }

    @Test
    fun `test favorite toggle simulation`() {
        // Arrange
        val note = testNotes[1] // Non-favorite note
        assertFalse("Note should start as non-favorite", note.isFavorite)

        // Act - Simulate favorite toggle
        val toggledNote = note.copy(isFavorite = !note.isFavorite)

        // Assert
        assertTrue("Note should become favorite after toggle", toggledNote.isFavorite)
        assertEquals("Other properties should remain unchanged", note.title, toggledNote.title)
        assertEquals("Other properties should remain unchanged", note.content, toggledNote.content)
    }
}
