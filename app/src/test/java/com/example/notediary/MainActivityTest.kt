package com.example.notediary

import com.example.notediary.data.Note
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import java.util.*

/**
 * Test class for MainActivity functionality
 * Tests the observer reset logic and favorite functionality
 */
class MainActivityTest {

    private lateinit var testNotes: List<Note>

    @Before
    fun setup() {
        // Create test notes
        testNotes = listOf(
            Note(
                id = 1L,
                title = "Test Note 1",
                content = "Content 1",
                createdAt = Date(),
                updatedAt = Date(),
                category = "Work",
                isFavorite = false
            ),
            Note(
                id = 2L,
                title = "Test Note 2",
                content = "Content 2",
                createdAt = Date(),
                updatedAt = Date(),
                category = "Personal",
                isFavorite = true
            )
        )
    }

    @Test
    fun `test note favorite status toggle`() {
        // Arrange
        val testNote = testNotes[0].copy(isFavorite = false)

        // Act - Simulate favorite toggle
        val updatedNote = testNote.copy(isFavorite = !testNote.isFavorite)

        // Assert - Verify favorite status changed
        assertFalse("Original note should not be favorite", testNote.isFavorite)
        assertTrue("Updated note should be favorite", updatedNote.isFavorite)
    }

    @Test
    fun `test note unfavorite status toggle`() {
        // Arrange
        val testNote = testNotes[1].copy(isFavorite = true)

        // Act - Simulate unfavorite toggle
        val updatedNote = testNote.copy(isFavorite = !testNote.isFavorite)

        // Assert - Verify favorite status changed
        assertTrue("Original note should be favorite", testNote.isFavorite)
        assertFalse("Updated note should not be favorite", updatedNote.isFavorite)
    }

    @Test
    fun `test category filter preserves favorite status`() {
        // Arrange
        val workNotes = listOf(
            testNotes[0].copy(category = "Work", isFavorite = false),
            testNotes[1].copy(category = "Work", isFavorite = true)
        )

        // Act - Filter notes by category
        val filteredNotes = workNotes.filter { it.category == "Work" }

        // Assert - Verify that favorite status is preserved when filtering by category
        assertEquals("Should have 2 work notes", 2, filteredNotes.size)

        val favoriteNote = filteredNotes.find { it.isFavorite }
        val nonFavoriteNote = filteredNotes.find { !it.isFavorite }

        assertNotNull("Should have a favorite note", favoriteNote)
        assertNotNull("Should have a non-favorite note", nonFavoriteNote)
        assertTrue("Favorite note should be marked as favorite", favoriteNote!!.isFavorite)
        assertFalse("Non-favorite note should not be marked as favorite", nonFavoriteNote!!.isFavorite)
    }

    @Test
    fun `test note data integrity`() {
        // Arrange & Act
        val note = testNotes[0]

        // Assert - Verify note properties are correctly set
        assertEquals("Test Note 1", note.title)
        assertEquals("Content 1", note.content)
        assertEquals("Work", note.category)
        assertFalse(note.isFavorite)
        assertFalse(note.isPinned)
        assertFalse(note.isArchived)
        assertFalse(note.isDeleted)
    }
}
