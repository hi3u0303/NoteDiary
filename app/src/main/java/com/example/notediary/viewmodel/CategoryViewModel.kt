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
    
    init {
        val categoryDao = NoteDatabase.getDatabase(application).categoryDao()
        repository = CategoryRepository(categoryDao)
        allCategories = repository.getAllCategories()
    }
    
    fun insertCategory(name: String, color: String = "#4CAF50"): Boolean {
        var success = false
        viewModelScope.launch {
            val category = Category(
                name = name,
                color = color,
                isDefault = false
            )
            val insertedId = repository.insertCategory(category)
            success = insertedId != -1L // -1 means insert was ignored due to conflict
            if (success) {
                // Update note counts after successful insertion
                repository.updateAllCategoryNoteCounts()
            }
        }
        return success
    }

    suspend fun insertCategoryAsync(name: String, color: String = "#4CAF50"): Boolean {
        val category = Category(
            name = name,
            color = color,
            isDefault = false
        )
        val insertedId = repository.insertCategory(category)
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
                Category(name = "Others", color = "#9E9E9E", isDefault = true, noteCount = 0),
                Category(name = "General", color = "#607D8B", isDefault = true, noteCount = 0)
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
}
