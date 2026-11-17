package com.colourmatch.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a user-created mood board.
 */
@Entity(tableName = "mood_boards")
data class MoodBoardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val roomType: String,
    val createdAt: Long
)
