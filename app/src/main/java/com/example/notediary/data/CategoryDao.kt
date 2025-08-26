package com.example.notediary.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface CategoryDao {
    
    @Query("""
        SELECT * FROM categories
        ORDER BY
            CASE
                WHEN name = 'Work' THEN 1
                WHEN name = 'Personal' THEN 2
                WHEN name = 'Others' THEN 3
                ELSE 4
            END,
            name ASC
    """)
    fun getAllCategories(): LiveData<List<Category>>
    
    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: Long): Category?
    
    @Query("SELECT * FROM categories WHERE name = :name")
    suspend fun getCategoryByName(name: String): Category?
    
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: Category): Long
    
    @Update
    suspend fun updateCategory(category: Category)
    
    @Delete
    suspend fun deleteCategory(category: Category)
    
    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)
    
    @Query("UPDATE categories SET noteCount = (SELECT COUNT(*) FROM notes WHERE category = :categoryName AND isDeleted = 0 AND isArchived = 0) WHERE name = :categoryName")
    suspend fun updateCategoryNoteCount(categoryName: String)

    @Query("UPDATE categories SET noteCount = (SELECT COUNT(*) FROM notes WHERE category = categories.name AND isDeleted = 0 AND isArchived = 0)")
    suspend fun updateAllCategoryNoteCounts()

    @Query("UPDATE categories SET noteCount = 0")
    suspend fun resetAllCategoryNoteCounts()

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    // Active category management
    @Query("SELECT * FROM categories WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveCategory(): Category?

    @Query("SELECT * FROM categories WHERE isActive = 1 LIMIT 1")
    fun getActiveCategoryLiveData(): LiveData<Category?>

    @Query("UPDATE categories SET isActive = 0")
    suspend fun deactivateAllCategories()

    @Query("UPDATE categories SET isActive = 1 WHERE name = :categoryName")
    suspend fun setActiveCategoryByName(categoryName: String)

    @Transaction
    suspend fun setActiveCategory(categoryName: String) {
        deactivateAllCategories()
        setActiveCategoryByName(categoryName)
    }

    // Sync methods for backup
    @Query("""
        SELECT * FROM categories
        ORDER BY
            CASE
                WHEN name = 'Work' THEN 1
                WHEN name = 'Personal' THEN 2
                WHEN name = 'Others' THEN 3
                ELSE 4
            END,
            name ASC
    """)
    suspend fun getAllCategoriesSync(): List<Category>
}
