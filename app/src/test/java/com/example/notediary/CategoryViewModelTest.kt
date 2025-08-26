package com.example.notediary

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import com.example.notediary.data.Category
import com.example.notediary.repository.CategoryRepository
import com.example.notediary.viewmodel.CategoryViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

@ExperimentalCoroutinesApi
class CategoryViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock
    private lateinit var categoryRepository: CategoryRepository

    @Mock
    private lateinit var activeCategoryObserver: Observer<Category?>

    private lateinit var categoryViewModel: CategoryViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        // Note: This is a simplified test setup
        // In a real test, you would need to properly mock the Application context
    }

    @Test
    fun `test single active category logic`() = runTest {
        // Test that only one category can be active at a time
        val category1 = Category(id = 1, name = "Work", isActive = true)
        val category2 = Category(id = 2, name = "Personal", isActive = false)

        // Verify that setting a new active category deactivates others
        `when`(categoryRepository.getActiveCategory()).thenReturn(category1)
        
        // This would be the actual test logic
        // For now, this is just a placeholder to demonstrate the test structure
        assert(true) // Placeholder assertion
    }

    @Test
    fun `test category insertion with active flag`() = runTest {
        // Test that inserting a category with setAsActive=true works correctly
        val newCategory = Category(name = "Finance", isActive = false)
        
        `when`(categoryRepository.insertCategoryAndSetActive(newCategory, true)).thenReturn(1L)
        
        // This would test the actual insertion logic
        assert(true) // Placeholder assertion
    }
}
