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
    version = 13,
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

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add note lock fields
                database.execSQL("ALTER TABLE notes ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE notes ADD COLUMN lockPin TEXT")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add unique constraint to category name
                // Create new table with unique constraint
                database.execSQL("""
                    CREATE TABLE categories_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        noteCount INTEGER NOT NULL DEFAULT 0,
                        color TEXT NOT NULL DEFAULT '#4CAF50',
                        isDefault INTEGER NOT NULL DEFAULT 0
                    )
                """)

                // Create unique index on name
                database.execSQL("CREATE UNIQUE INDEX index_categories_name ON categories_new(name)")

                // Copy data from old table, removing duplicates (keep first occurrence)
                database.execSQL("""
                    INSERT INTO categories_new (id, name, noteCount, color, isDefault)
                    SELECT id, name, noteCount, color, isDefault
                    FROM categories
                    WHERE id IN (
                        SELECT MIN(id)
                        FROM categories
                        GROUP BY LOWER(name)
                    )
                """)

                // Drop old table and rename new one
                database.execSQL("DROP TABLE categories")
                database.execSQL("ALTER TABLE categories_new RENAME TO categories")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add isActive column to categories table
                database.execSQL("ALTER TABLE categories ADD COLUMN isActive INTEGER NOT NULL DEFAULT 0")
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
                .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13)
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
            // Add default categories only (no sample notes)
            val database = INSTANCE
            database?.let { db ->
                val categoryDao = db.categoryDao()

                val defaultCategories = listOf(
                    Category(name = "Work", color = "#2196F3", isDefault = true, noteCount = 0),
                    Category(name = "Personal", color = "#4CAF50", isDefault = true, noteCount = 0),
                    Category(name = "Others", color = "#9E9E9E", isDefault = true, noteCount = 0)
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

            // No sample notes are created - app starts with empty folder
        }
    }
}
