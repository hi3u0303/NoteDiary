package com.example.notediary.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Date

@Database(
    entities = [Note::class, Category::class],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class NoteDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun categoryDao(): CategoryDao
    
    companion object {
        @Volatile
        private var INSTANCE: NoteDatabase? = null
        
        fun getDatabase(context: Context): NoteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NoteDatabase::class.java,
                    "note_database"
                )
                .addCallback(NoteDatabaseCallback())
                .fallbackToDestructiveMigration() // For development
                .build()
                INSTANCE = instance
                instance
            }
        }
        
        private class NoteDatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateDatabase(database.noteDao())
                    }
                }
            }
        }
        
        suspend fun populateDatabase(noteDao: NoteDao) {
            // Add sample data
            val currentDate = Date()

            // Add default categories
            val database = INSTANCE
            database?.let { db ->
                val categoryDao = db.categoryDao()

                val defaultCategories = listOf(
                    Category(name = "Personal", color = "#4CAF50", isDefault = true),
                    Category(name = "Work", color = "#2196F3", isDefault = true),
                    Category(name = "Study", color = "#FF9800", isDefault = true),
                    Category(name = "Sport", color = "#E91E63", isDefault = true),
                    Category(name = "Class", color = "#9C27B0", isDefault = true),
                    Category(name = "Test", color = "#F44336", isDefault = true),
                    Category(name = "School", color = "#3F51B5", isDefault = true),
                    Category(name = "Music", color = "#009688", isDefault = true),
                    Category(name = "Game", color = "#795548", isDefault = true)
                )

                defaultCategories.forEach { category ->
                    categoryDao.insertCategory(category)
                }
            }

            val sampleNotes = listOf(
                Note(
                    title = "Welcome to NoteDiary",
                    content = "This is your first note! You can create, edit, and organize your thoughts here.",
                    createdAt = currentDate,
                    updatedAt = currentDate,
                    category = "Welcome",
                    isFavorite = true
                ),
                Note(
                    title = "Shopping List",
                    content = "- Milk\n- Bread\n- Eggs\n- Apples\n- Chicken",
                    createdAt = currentDate,
                    updatedAt = currentDate,
                    category = "Personal"
                ),
                Note(
                    title = "Meeting Notes",
                    content = "Discussed project timeline and deliverables. Next meeting scheduled for next week.",
                    createdAt = currentDate,
                    updatedAt = currentDate,
                    category = "Work"
                )
            )
            
            sampleNotes.forEach { note ->
                noteDao.insertNote(note)
            }
        }
    }
}
