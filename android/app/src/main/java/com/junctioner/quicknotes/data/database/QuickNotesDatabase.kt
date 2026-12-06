package com.junctioner.quicknotes.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [NoteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class QuickNotesDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var instance: QuickNotesDatabase? = null

        fun getInstance(context: Context): QuickNotesDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuickNotesDatabase::class.java,
                    "quick-notes.db"
                ).build().also { instance = it }
            }
    }
}
