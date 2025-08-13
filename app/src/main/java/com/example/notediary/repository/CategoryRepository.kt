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

    // Sync methods for backup
    suspend fun getAllCategoriesSync(): List<Category> {
        return categoryDao.getAllCategoriesSync()
    }
}
