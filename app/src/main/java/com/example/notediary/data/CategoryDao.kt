package com.example.notediary.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface CategoryDao {
    
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): LiveData<List<Category>>
    
    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: Long): Category?
    
    @Query("SELECT * FROM categories WHERE name = :name")
    suspend fun getCategoryByName(name: String): Category?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Category): Long
    
    @Update
    suspend fun updateCategory(category: Category)
    
    @Delete
    suspend fun deleteCategory(category: Category)
    
    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)
    
    @Query("UPDATE categories SET noteCount = (SELECT COUNT(*) FROM notes WHERE category = :categoryName) WHERE name = :categoryName")
    suspend fun updateCategoryNoteCount(categoryName: String)
    
    @Query("UPDATE categories SET noteCount = (SELECT COUNT(*) FROM notes WHERE category = categories.name)")
    suspend fun updateAllCategoryNoteCounts()

    // Sync methods for backup
    @Query("SELECT * FROM categories ORDER BY name ASC")
    suspend fun getAllCategoriesSync(): List<Category>
}
