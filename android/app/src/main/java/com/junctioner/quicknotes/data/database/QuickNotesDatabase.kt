package com.junctioner.quicknotes.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [NoteEntity::class, NoteFragmentEntity::class],
    version = 2,
    exportSchema = false
)
abstract class QuickNotesDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS note_fragments (
                        id TEXT NOT NULL PRIMARY KEY,
                        groupId TEXT,
                        draftKey TEXT NOT NULL,
                        content TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        createdLatitude REAL,
                        createdLongitude REAL,
                        createdAddress TEXT,
                        updatedLatitude REAL,
                        updatedLongitude REAL,
                        updatedAddress TEXT,
                        sortOrder INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    """
                    INSERT INTO note_fragments (
                        id, groupId, draftKey, content, createdAt, updatedAt,
                        createdLatitude, createdLongitude, createdAddress,
                        updatedLatitude, updatedLongitude, updatedAddress, sortOrder
                    )
                    SELECT
                        'legacy-' || id, id, 'legacy-' || id, content, createdAt, createdAt,
                        latitude, longitude, address,
                        latitude, longitude, address, 0
                    FROM notes
                    """.trimIndent()
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_note_fragments_groupId ON note_fragments(groupId)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_note_fragments_draftKey ON note_fragments(draftKey)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_note_fragments_groupId_sortOrder ON note_fragments(groupId, sortOrder)"
                )
            }
        }

        @Volatile
        private var instance: QuickNotesDatabase? = null

        fun getInstance(context: Context): QuickNotesDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuickNotesDatabase::class.java,
                    "quick-notes.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
