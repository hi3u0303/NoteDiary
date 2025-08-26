package com.example.notediary.repository

import androidx.lifecycle.LiveData
import com.example.notediary.data.Category
import com.example.notediary.data.CategoryDao

class CategoryRepository(private val categoryDao: CategoryDao) {
    
    fun getAllCategories(): LiveData<List<Category>> {
        return categoryDao.getAllCategories()
    }
    
    suspend fun getCategoryById(id: Long): Category? {
        return categoryDao.getCategoryById(id)
    }
    
    suspend fun getCategoryByName(name: String): Category? {
        return categoryDao.getCategoryByName(name)
    }
    
    suspend fun insertCategory(category: Category): Long {
        return categoryDao.insertCategory(category)
    }
    
    suspend fun updateCategory(category: Category) {
        categoryDao.updateCategory(category)
    }
    
    suspend fun deleteCategory(category: Category) {
        categoryDao.deleteCategory(category)
    }
    
    suspend fun deleteCategoryById(id: Long) {
        categoryDao.deleteCategoryById(id)
    }
    
    suspend fun updateCategoryNoteCount(categoryName: String) {
        categoryDao.updateCategoryNoteCount(categoryName)
    }
    
    suspend fun updateAllCategoryNoteCounts() {
        categoryDao.updateAllCategoryNoteCounts()
    }

    suspend fun resetAllCategoryNoteCounts() {
        categoryDao.resetAllCategoryNoteCounts()
    }

    suspend fun recreateDefaultCategories() {
        categoryDao.deleteAllCategories()
        val defaultCategories = listOf(
            Category(name = "Work", color = "#2196F3", isDefault = true, noteCount = 0),
            Category(name = "Personal", color = "#4CAF50", isDefault = true, noteCount = 0),
            Category(name = "Others", color = "#9E9E9E", isDefault = true, noteCount = 0)
        )
        defaultCategories.forEach { category ->
            categoryDao.insertCategory(category)
        }
        categoryDao.updateAllCategoryNoteCounts()
    }

    // Active category management
    suspend fun getActiveCategory(): Category? {
        return categoryDao.getActiveCategory()
    }

    fun getActiveCategoryLiveData(): LiveData<Category?> {
        return categoryDao.getActiveCategoryLiveData()
    }

    suspend fun setActiveCategory(categoryName: String) {
        categoryDao.setActiveCategory(categoryName)
    }

    suspend fun deactivateAllCategories() {
        categoryDao.deactivateAllCategories()
    }

    // Insert category and optionally set as active
    suspend fun insertCategoryAndSetActive(category: Category, setAsActive: Boolean = true): Long {
        val insertedId = categoryDao.insertCategory(category)
        if (insertedId != -1L && setAsActive) {
            categoryDao.setActiveCategory(category.name)
        }
        return insertedId
    }

    // Auto-create category if it doesn't exist
    suspend fun ensureCategoryExists(categoryName: String): Boolean {
        if (categoryName.isBlank()) return false

        val existingCategory = getCategoryByName(categoryName)
        if (existingCategory == null) {
            // Category doesn't exist, create it
            val newCategory = Category(
                name = categoryName,
                color = getColorForCategory(categoryName),
                isDefault = false,
                noteCount = 0
            )
            val insertedId = insertCategory(newCategory)
            return insertedId != -1L
        }
        return true // Category already exists
    }

    private fun getColorForCategory(categoryName: String): String {
        return when (categoryName.lowercase()) {
            "work" -> "#2196F3"
            "personal" -> "#4CAF50"
            "others" -> "#9E9E9E"
            "finance" -> "#FF9800"
            "health" -> "#E91E63"
            "fitness" -> "#9C27B0"
            "learn" -> "#3F51B5"
            "project" -> "#FF5722"
            "shopping" -> "#795548"
            "reminder" -> "#607D8B"
            "travel" -> "#00BCD4"
            "food" -> "#FFC107"
            "entertainment" -> "#8BC34A"
            "home" -> "#CDDC39"
            "social" -> "#FF4081"
            "goals" -> "#673AB7"
            "ideas" -> "#009688"
            "music" -> "#FFEB3B"
            "technology" -> "#424242"
            else -> "#757575" // Default gray for custom categories
        }
    }

    // Migration method to update existing "General" notes to "Others"
    suspend fun migrateGeneralToOthers(noteDao: com.example.notediary.data.NoteDao) {
        // Update all notes with category "General" to "Others"
        noteDao.updateNotesCategory("General", "Others")

        // Remove "General" category if it exists
        val generalCategory = getCategoryByName("General")
        if (generalCategory != null) {
            deleteCategory(generalCategory)
        }

        // Ensure "Others" category exists
        ensureCategoryExists("Others")

        // Update category note counts
        updateAllCategoryNoteCounts()
    }

    // Sync methods for backup
    suspend fun getAllCategoriesSync(): List<Category> {
        return categoryDao.getAllCategoriesSync()
    }
}
