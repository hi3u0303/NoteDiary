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
            Category(name = "Others", color = "#9E9E9E", isDefault = true, noteCount = 0),
            Category(name = "General", color = "#607D8B", isDefault = true, noteCount = 0)
        )
        defaultCategories.forEach { category ->
            categoryDao.insertCategory(category)
        }
        categoryDao.updateAllCategoryNoteCounts()
    }

    // Sync methods for backup
    suspend fun getAllCategoriesSync(): List<Category> {
        return categoryDao.getAllCategoriesSync()
    }
}
