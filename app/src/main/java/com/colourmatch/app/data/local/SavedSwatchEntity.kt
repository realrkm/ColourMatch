package com.colourmatch.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity representing a color or paint swatch saved to a [MoodBoardEntity].
 */
@Entity(
    tableName = "saved_swatches",
    foreignKeys = [
        ForeignKey(
            entity = MoodBoardEntity::class,
            parentColumns = ["id"],
            childColumns = ["boardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("boardId")]
)
data class SavedSwatchEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val boardId: Long,
    val hex: String,
    val name: String,
    val brand: String? = null,
    val code: String? = null,
    val role: String? = null,
    val createdAt: Long
)
