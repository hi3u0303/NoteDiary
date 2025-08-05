package com.example.notediary.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Date

@Database(
    entities = [Note::class, Category::class, Tag::class, NoteTag::class],
    version = 10,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class NoteDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao
    
    companion object {
        @Volatile
        private var INSTANCE: NoteDatabase? = null

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE notes ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE notes ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE notes ADD COLUMN deletedAt INTEGER")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE notes ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // No schema changes needed for version 9, just version bump
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Create tags table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `tags` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `color` TEXT NOT NULL DEFAULT '#2196F3',
                        `createdAt` INTEGER NOT NULL
                    )
                """)

                // Create note_tags junction table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `note_tags` (
                        `noteId` INTEGER NOT NULL,
                        `tagId` INTEGER NOT NULL,
                        PRIMARY KEY(`noteId`, `tagId`),
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON DELETE CASCADE,
                        FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON DELETE CASCADE
                    )
                """)

                // Create indices for better performance
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_note_tags_noteId` ON `note_tags` (`noteId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_note_tags_tagId` ON `note_tags` (`tagId`)")
            }
        }

        fun getDatabase(context: Context): NoteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NoteDatabase::class.java,
                    "note_database"
                )
                .addCallback(NoteDatabaseCallback())
                .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                .fallbackToDestructiveMigration()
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

                // Add default tags
                val tagDao = db.tagDao()
                val defaultTags = listOf(
                    Tag(name = "Important", color = "#F44336"),
                    Tag(name = "Urgent", color = "#FF5722"),
                    Tag(name = "Ideas", color = "#9C27B0"),
                    Tag(name = "Todo", color = "#2196F3"),
                    Tag(name = "Meeting", color = "#4CAF50"),
                    Tag(name = "Project", color = "#FF9800"),
                    Tag(name = "Personal", color = "#E91E63"),
                    Tag(name = "Work", color = "#607D8B")
                )

                defaultTags.forEach { tag ->
                    tagDao.insertTag(tag)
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
