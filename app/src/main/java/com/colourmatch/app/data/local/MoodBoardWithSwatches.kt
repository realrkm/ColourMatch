package com.colourmatch.app.data.local

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Room projection combining a [MoodBoardEntity] with all of its [SavedSwatchEntity] items.
 */
data class MoodBoardWithSwatches(
    @Embedded
    val board: MoodBoardEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "boardId"
    )
    val swatches: List<SavedSwatchEntity>
)
