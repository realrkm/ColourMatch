package com.colourmatch.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Main Room database for ColourMatch mood boards and saved swatches.
 */
@Database(
    entities = [MoodBoardEntity::class, SavedSwatchEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ColourMatchDatabase : RoomDatabase() {
    abstract fun moodBoardDao(): MoodBoardDao
}
