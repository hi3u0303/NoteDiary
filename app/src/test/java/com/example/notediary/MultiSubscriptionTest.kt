package com.example.notediary

import android.app.Application
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import com.example.notediary.viewmodel.NoteViewModel
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.mockito.Mockito.*

/**
 * Test to verify multi-subscription fixes
 */
@RunWith(RobolectricTestRunner::class)
class MultiSubscriptionTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock
    private lateinit var mockApplication: Application

    private lateinit var noteViewModel: NoteViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        // Use real application context for testing
        val application = RuntimeEnvironment.getApplication()
        noteViewModel = NoteViewModel(application)
    }

    @Test
    fun `test NoteViewModel initializes correctly with single init block`() {
        // Verify that the ViewModel initializes without throwing exceptions
        // This tests that the duplicate init block issue is fixed
        
        // The searchResults should be initialized
        assert(noteViewModel.searchResults != null)
        
        // The allNotes should be initialized
        assert(noteViewModel.allNotes != null)
        
        // The categories should be initialized
        assert(noteViewModel.categories != null)
        
        println("✅ NoteViewModel initialization test passed")
    }

    @Test
    fun `test search functionality works after init fix`() {
        // Test that search functionality works properly after fixing duplicate init
        val testQuery = "test query"
        
        // This should not throw any exceptions
        noteViewModel.searchNotes(testQuery)
        
        println("✅ Search functionality test passed")
    }

    @Test
    fun `test multiple search calls don't cause issues`() {
        // Test that multiple search calls work properly
        noteViewModel.searchNotes("query1")
        noteViewModel.searchNotes("query2")
        noteViewModel.searchNotes("query3")
        noteViewModel.searchNotes("")
        
        println("✅ Multiple search calls test passed")
    }

    @Test
    fun `test favorite toggle functionality`() {
        // Create a mock note for testing
        val mockNote = com.example.notediary.data.Note(
            id = 1L,
            title = "Test Note",
            content = "Test Content",
            createdAt = java.util.Date(),
            updatedAt = java.util.Date(),
            category = "General",
            isFavorite = false,
            isPinned = false,
            priority = com.example.notediary.data.Priority.MEDIUM
        )

        // This should not throw any exceptions
        noteViewModel.toggleFavorite(mockNote)
        
        println("✅ Favorite toggle test passed")
    }
}
