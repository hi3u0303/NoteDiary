package com.example.notediary.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.example.notediary.data.Category
import com.example.notediary.data.NoteDatabase
import com.example.notediary.repository.CategoryRepository
import kotlinx.coroutines.launch

class CategoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CategoryRepository
    val allCategories: LiveData<List<Category>>
    val activeCategory: LiveData<Category?>

    init {
        val categoryDao = NoteDatabase.getDatabase(application).categoryDao()
        repository = CategoryRepository(categoryDao)
        allCategories = repository.getAllCategories()
        activeCategory = repository.getActiveCategoryLiveData()
    }
    
    fun insertCategory(name: String, color: String = "#4CAF50", setAsActive: Boolean = true): Boolean {
        android.util.Log.d("CategoryViewModel", "insertCategory called: $name, setAsActive: $setAsActive")
        var success = false
        viewModelScope.launch {
            val category = Category(
                name = name,
                color = color,
                isDefault = false
            )
            val insertedId = repository.insertCategoryAndSetActive(category, setAsActive)
            success = insertedId != -1L // -1 means insert was ignored due to conflict
            android.util.Log.d("CategoryViewModel", "insertCategory result: $success, insertedId: $insertedId")
            if (success) {
                // Update note counts after successful insertion
                repository.updateAllCategoryNoteCounts()
                android.util.Log.d("CategoryViewModel", "Category note counts updated")
            }
        }
        return success
    }

    suspend fun insertCategoryAsync(name: String, color: String = "#4CAF50", setAsActive: Boolean = true): Boolean {
        val category = Category(
            name = name,
            color = color,
            isDefault = false
        )
        val insertedId = repository.insertCategoryAndSetActive(category, setAsActive)
        val success = insertedId != -1L
        if (success) {
            repository.updateAllCategoryNoteCounts()
        }
        return success
    }
    
    fun updateCategory(category: Category) {
        viewModelScope.launch {
            repository.updateCategory(category)
        }
    }
    
    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            // Update note counts after deletion
            repository.updateAllCategoryNoteCounts()
        }
    }
    
    fun renameCategory(oldName: String, newName: String) {
        viewModelScope.launch {
            val category = repository.getCategoryByName(oldName)
            category?.let {
                val updatedCategory = it.copy(name = newName)
                repository.updateCategory(updatedCategory)

                // Update all notes with the old category name to use the new name
                val noteDao = NoteDatabase.getDatabase(getApplication()).noteDao()
                noteDao.updateNotesCategory(oldName, newName)
            }
        }
    }
    
    fun updateAllCategoryNoteCounts() {
        viewModelScope.launch {
            repository.updateAllCategoryNoteCounts()
        }
    }

    fun resetAndUpdateCategoryNoteCounts() {
        viewModelScope.launch {
            repository.resetAllCategoryNoteCounts()
            repository.updateAllCategoryNoteCounts()
        }
    }

    fun recreateDefaultCategories() {
        viewModelScope.launch {
            repository.recreateDefaultCategories()
        }
    }

    fun ensureDefaultCategories() {
        viewModelScope.launch {
            val defaultCategories = listOf(
                Category(name = "Work", color = "#2196F3", isDefault = true, noteCount = 0),
                Category(name = "Personal", color = "#4CAF50", isDefault = true, noteCount = 0),
                Category(name = "Others", color = "#9E9E9E", isDefault = true, noteCount = 0)
            )

            defaultCategories.forEach { defaultCategory ->
                val existingCategory = repository.getCategoryByName(defaultCategory.name)
                if (existingCategory == null) {
                    repository.insertCategory(defaultCategory)
                }
            }

            // Force update note counts to ensure correct values
            repository.updateAllCategoryNoteCounts()
        }
    }

    // Auto-create category when saving note
    suspend fun ensureCategoryExists(categoryName: String): Boolean {
        return repository.ensureCategoryExists(categoryName)
    }

    // Migration method to update existing "General" notes to "Others"
    fun migrateGeneralToOthers() {
        viewModelScope.launch {
            val noteDao = com.example.notediary.data.NoteDatabase.getDatabase(getApplication()).noteDao()
            repository.migrateGeneralToOthers(noteDao)
        }
    }

    // Active category management
    suspend fun getActiveCategory(): Category? {
        return repository.getActiveCategory()
    }

    fun setActiveCategory(categoryName: String) {
        viewModelScope.launch {
            repository.setActiveCategory(categoryName)
        }
    }

    fun deactivateAllCategories() {
        viewModelScope.launch {
            repository.deactivateAllCategories()
        }
    }

    // Get current active category name synchronously from LiveData
    fun getCurrentActiveCategoryName(): String? {
        return activeCategory.value?.name
    }
}
