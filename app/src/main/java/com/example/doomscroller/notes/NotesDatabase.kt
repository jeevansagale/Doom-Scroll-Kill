package com.example.doomscroller.notes

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal class NotesDatabase private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE notes (
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                body TEXT NOT NULL,
                attachment_path TEXT,
                attachment_mime TEXT,
                created_at INTEGER NOT NULL,
                reminder_at INTEGER NOT NULL,
                reviewed_at INTEGER,
                note_type TEXT NOT NULL DEFAULT 'TEXT'
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX index_notes_reminder_at ON notes(reminder_at)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE notes ADD COLUMN note_type TEXT NOT NULL DEFAULT 'TEXT'")
        }
    }

    companion object {
        private const val DATABASE_NAME = "doomscroller_notes.db"
        private const val DATABASE_VERSION = 2

        @Volatile
        private var INSTANCE: NotesDatabase? = null

        fun getInstance(context: Context): NotesDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: NotesDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
